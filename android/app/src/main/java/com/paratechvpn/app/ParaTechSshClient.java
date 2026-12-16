package com.paratechvpn.app;

import android.content.Context;
import android.net.VpnService;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.InetSocketAddress;

import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Properties;

public class ParaTechSshClient {

    private Session session;
    private volatile String lastError = "Aucun test effectué.";

    public String getLastError() {
        return lastError;
    }

    public synchronized boolean connectSaved(Context context) {
        return connectSaved(context, null);
    }

    public synchronized boolean connectSaved(
            Context context, VpnService vpnService) {
        try {
            String host = SshConfigStore.getHost(context);
            int port = SshConfigStore.getPort(context);
            String username = SshConfigStore.getUsername(context);
            String password = SshConfigStore.getPassword(context);

            if (password == null || password.isEmpty()) {
                lastError = "Mot de passe SSH manquant.";
                return false;
            }

            String fingerprint =
                SshHostKeyStore.getFingerprint(context, host, port);

            if (fingerprint == null || fingerprint.isEmpty()) {
                lastError = "Empreinte SSH non enregistrée pour ce serveur.";
                return false;
            }

            return connectVerified(
                context, host, port, username, password, vpnService
            );

        } catch (Exception e) {
            lastError = describeError(e);
            disconnect();
            return false;
        }
    }

    private synchronized boolean connectVerified(
            Context context,
            String host,
            int port,
            String username,
            String password,
            VpnService vpnService
    ) {
        disconnect();
        Session newSession = null;

        try {
            if (host == null || host.trim().isEmpty()) {
                lastError = "Adresse du serveur manquante.";
                return false;
            }

            if (username == null || username.trim().isEmpty()) {
                lastError = "Nom utilisateur SSH manquant.";
                return false;
            }

            if (password == null || password.isEmpty()) {
                lastError = "Mot de passe SSH manquant.";
                return false;
            }

            if (port < 1 || port > 65535) {
                lastError = "Port SSH invalide.";
                return false;
            }

            JSch jsch = new JSch();

            jsch.setHostKeyRepository(
                SshHostKeyStore.createRepository(context, host, port)
            );

            newSession = jsch.getSession(
                username.trim(), host.trim(), port
            );

            newSession.setPassword(password);

            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "yes");
            config.put("server_host_key", "rsa-sha2-512,rsa-sha2-256,ssh-rsa");
            config.put(
                "HostKeyAlias",
                host.trim().toLowerCase() + ":" + port
            );

            newSession.setConfig(config);
            newSession.setTimeout(15000);

            // PARA_TECH_PROTECTED_SSH_SOCKET_V1
            if (vpnService != null) {
                newSession.setSocketFactory(new com.jcraft.jsch.SocketFactory() {
                    @Override
                    public Socket createSocket(String socketHost, int socketPort)
                            throws IOException {
                        Socket socket = new Socket();

                        // Initialiser le socket avant sa protection VPN.
                        socket.bind(new InetSocketAddress(0));

                        boolean protectedSocket = vpnService.protect(socket);

                        android.util.Log.e(
                            "PARA_VPN_SSH",
                            "protect=" + protectedSocket
                            + " service=" + vpnService.getClass().getName()
                            + " permission="
                            + (VpnService.prepare(vpnService) == null)
                            + " socketClosed=" + socket.isClosed()
                        );

                        if (!protectedSocket) {
                            String permissionState =
                                VpnService.prepare(vpnService) == null
                                ? "ACCORDEE" : "MANQUANTE";

                            lastError =
                                "PROTECT_SOCKET_FALSE"
                                + " | permission=" + permissionState
                                + " | service=" + vpnService.getClass().getName()
                                + " | api=" + android.os.Build.VERSION.SDK_INT
                                + " | socketClosed=" + socket.isClosed();

                            socket.close();
                            throw new IOException(lastError);
                        }

                        socket.connect(
                            new InetSocketAddress(socketHost, socketPort),
                            15000
                        );
                        return socket;
                    }

                    @Override
                    public InputStream getInputStream(Socket socket)
                            throws IOException {
                        return socket.getInputStream();
                    }

                    @Override
                    public OutputStream getOutputStream(Socket socket)
                            throws IOException {
                        return socket.getOutputStream();
                    }
                });
            }

            newSession.connect(15000);

            if (!newSession.isConnected()) {
                lastError = "Le serveur n'a pas établi la connexion.";
                newSession.disconnect();
                return false;
            }

            session = newSession;
            lastError = "Connexion SSH établie. Empreinte vérifiée.";
            return true;

        } catch (Exception e) {
            lastError = describeError(e);

            if (newSession != null) {
                newSession.disconnect();
            }

            session = null;
            return false;
        }
    }

    private String describeError(Throwable error) {
        Throwable current = error;

        while (current != null) {
            if (current instanceof UnknownHostException) {
                return "Serveur introuvable. Vérifie son adresse.";
            }

            if (current instanceof ConnectException) {
                return "Connexion refusée. Vérifie le port SSH et le serveur.";
            }

            if (current instanceof SocketTimeoutException) {
                return "Délai dépassé. Serveur inaccessible ou réseau bloqué.";
            }

            String message = current.getMessage();

            if (message != null) {
                String lower = message.toLowerCase();

                if (lower.contains("auth fail")
                        || lower.contains("authentication")) {
                    return "Authentification refusée. Vérifie le compte SSH.";
                }

                if (lower.contains("hostkey")
                        || lower.contains("host key")
                        || lower.contains("fingerprint")) {
                    return "Empreinte du serveur incorrecte ou non reconnue. Connexion bloquée par sécurité.";
                }

                if (lower.contains("unknownhost")) {
                    return "Serveur introuvable. Vérifie son adresse.";
                }

                if (lower.contains("timeout")) {
                    return "Délai dépassé. Vérifie le réseau et le port.";
                }

                if (lower.contains("connection refused")) {
                    return "Connexion refusée par le serveur.";
                }
            }

            current = current.getCause();
        }

        return "Erreur SSH : " +
            (error.getMessage() == null
                ? "cause inconnue."
                : error.getMessage());
    }

    // Connexion sans empreinte vérifiée interdite.
    public synchronized boolean connect(
            String host,
            int port,
            String username,
            String password
    ) {
        lastError = "Connexion directe interdite sans empreinte vérifiée.";
        return false;
    }

    public synchronized boolean isConnected() {
        return session != null && session.isConnected();
    }

    public synchronized void disconnect() {
        if (session != null) {
            session.disconnect();
            session = null;
        }
    }

    // PARA_TECH_DIRECT_TCP_CHANNEL_V1
    public synchronized com.jcraft.jsch.ChannelDirectTCPIP
    openDirectTcpChannel(String host, int port) throws Exception {
        if (session == null || !session.isConnected()) {
            throw new IllegalStateException("Connexion SSH non disponible.");
        }

        if (host == null || host.trim().isEmpty()
                || port < 1 || port > 65535) {
            throw new IllegalArgumentException("Destination TCP invalide.");
        }

        com.jcraft.jsch.ChannelDirectTCPIP channel =
            (com.jcraft.jsch.ChannelDirectTCPIP)
                session.openChannel("direct-tcpip");

        try {
            channel.setHost(host);
            channel.setPort(port);
            channel.setOrgIPAddress("127.0.0.1");
            channel.setOrgPort(0);
            channel.connect(15000);
            return channel;
        } catch (Exception e) {
            channel.disconnect();
            throw e;
        }
    }

}
