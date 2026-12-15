package com.paratechvpn.app;

import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import java.util.Properties;

public final class SshConnectionEngine {

    private static Session session;

    private SshConnectionEngine() {}

    public static synchronized void connect(
            String host,
            int port,
            String username,
            String password) throws Exception {

        disconnect();

        if (host == null || host.trim().isEmpty()
                || username == null || username.trim().isEmpty()
                || password == null || password.isEmpty()
                || port < 1 || port > 65535) {
            throw new IllegalArgumentException("Profil SSH invalide");
        }

        SshSessionStatus.setState(SshConnectionState.CONNECTING);

        try {
            JSch jsch = new JSch();

            Session candidate = jsch.getSession(
                username, host.trim(), port);

            candidate.setPassword(password);

            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "yes");
            candidate.setConfig(config);

            SshSessionStatus.setState(SshConnectionState.AUTHENTICATING);

            candidate.connect(15000);

            if (!candidate.isConnected()) {
                throw new Exception("Session SSH non établie");
            }

            session = candidate;
            SshSessionStatus.setState(SshConnectionState.CONNECTED);

        } catch (Exception e) {
            session = null;
            SshSessionStatus.setState(SshConnectionState.ERROR);
            throw e;
        }
    }

    public static synchronized void disconnect() {
        if (session != null) {
            session.disconnect();
            session = null;
        }
        SshSessionStatus.setState(SshConnectionState.DISCONNECTED);
    }

    public static synchronized boolean isConnected() {
        return session != null && session.isConnected();
    }
}
