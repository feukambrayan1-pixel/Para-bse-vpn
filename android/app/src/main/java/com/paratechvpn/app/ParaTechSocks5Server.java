package com.paratechvpn.app;

import com.jcraft.jsch.ChannelDirectTCPIP;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.Collections;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class ParaTechSocks5Server {

    private final ExecutorService workers =
        Executors.newCachedThreadPool();

    private final Set<Socket> activeSockets =
        Collections.newSetFromMap(
            new ConcurrentHashMap<Socket, Boolean>()
        );

    private volatile boolean running;
    private ServerSocket serverSocket;
    private Thread acceptThread;
    private ParaTechSshClient sshClient;

    public synchronized boolean start(
            int localPort, ParaTechSshClient client) throws IOException {

        if (running) return true;

        if (client == null || !client.isConnected()) {
            throw new IOException("Connexion SSH non disponible.");
        }

        if (localPort < 1024 || localPort > 65535) {
            throw new IOException("Port local invalide.");
        }

        sshClient = client;
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(
            InetAddress.getByName("127.0.0.1"), localPort
        ));

        running = true;

        acceptThread = new Thread(() -> {
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    socket.setTcpNoDelay(true);
                    activeSockets.add(socket);
                    workers.execute(() -> handleClient(socket));
                } catch (IOException e) {
                    if (running) stop();
                }
            }
        }, "PARA-SOCKS5-ACCEPT");

        acceptThread.start();
        return true;
    }

    public synchronized void stop() {
        running = false;

        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {
        }

        for (Socket socket : activeSockets) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }

        activeSockets.clear();
    }

    public boolean isRunning() {
        return running;
    }

    private void handleClient(Socket socket) {
        ChannelDirectTCPIP channel = null;
        boolean replied = false;

        try {
            InputStream clientIn = socket.getInputStream();
            OutputStream clientOut = socket.getOutputStream();

            socket.setSoTimeout(30000);

            int version = readByte(clientIn);
            int methodCount = readByte(clientIn);

            if (version != 5 || methodCount < 1) return;

            byte[] methods = new byte[methodCount];
            readFully(clientIn, methods);

            boolean noAuth = false;
            for (byte method : methods) {
                if ((method & 255) == 0) noAuth = true;
            }

            if (!noAuth) {
                clientOut.write(new byte[] {5, (byte) 255});
                clientOut.flush();
                return;
            }

            clientOut.write(new byte[] {5, 0});
            clientOut.flush();

            int requestVersion = readByte(clientIn);
            int command = readByte(clientIn);
            readByte(clientIn); // RSV
            int addressType = readByte(clientIn);

            if (requestVersion != 5 || command != 1) {
                sendReply(clientOut, 7);
                replied = true;
                return;
            }

            String host;

            if (addressType == 1) {
                byte[] address = new byte[4];
                readFully(clientIn, address);
                host = InetAddress.getByAddress(address).getHostAddress();

            } else if (addressType == 3) {
                int length = readByte(clientIn);
                byte[] domain = new byte[length];
                readFully(clientIn, domain);
                host = new String(domain, "UTF-8");

            } else if (addressType == 4) {
                byte[] address = new byte[16];
                readFully(clientIn, address);
                host = InetAddress.getByAddress(address).getHostAddress();

            } else {
                sendReply(clientOut, 8);
                replied = true;
                return;
            }

            int port = (readByte(clientIn) << 8) | readByte(clientIn);

            if (port < 1 || port > 65535) {
                sendReply(clientOut, 1);
                replied = true;
                return;
            }

            if (sshClient == null || !sshClient.isConnected()) {
                sendReply(clientOut, 1);
                replied = true;
                return;
            }

            channel = sshClient.openDirectTcpChannel(host, port);

            socket.setSoTimeout(0);
            sendReply(clientOut, 0);
            replied = true;

            InputStream sshIn = channel.getInputStream();
            OutputStream sshOut = channel.getOutputStream();

            ChannelDirectTCPIP activeChannel = channel;

            Future<?> upload = workers.submit(() ->
                copy(clientIn, sshOut)
            );

            Future<?> download = workers.submit(() ->
                copy(sshIn, clientOut)
            );

            try {
                upload.get();
            } finally {
                download.cancel(true);
                activeChannel.disconnect();
            }

        } catch (Exception e) {
            if (!replied) {
                try {
                    sendReply(socket.getOutputStream(), 1);
                } catch (Exception ignored) {
                }
            }
        } finally {
            if (channel != null) channel.disconnect();
            activeSockets.remove(socket);
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static void copy(InputStream in, OutputStream out) {
        byte[] buffer = new byte[8192];

        try {
            int count;
            while ((count = in.read(buffer)) != -1) {
                out.write(buffer, 0, count);
                out.flush();
            }
        } catch (IOException ignored) {
        }
    }

    private static int readByte(InputStream in) throws IOException {
        int value = in.read();
        if (value < 0) throw new IOException("Flux SOCKS5 interrompu.");
        return value;
    }

    private static void readFully(InputStream in, byte[] data)
            throws IOException {
        int offset = 0;
        while (offset < data.length) {
            int count = in.read(data, offset, data.length - offset);
            if (count < 0) throw new IOException("Paquet SOCKS5 incomplet.");
            offset += count;
        }
    }

    private static void sendReply(OutputStream out, int status)
            throws IOException {
        out.write(new byte[] {
            5, (byte) status, 0, 1, 0, 0, 0, 0, 0, 0
        });
        out.flush();
    }
}
