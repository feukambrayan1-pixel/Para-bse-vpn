package com.paratechvpn.app;

import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;

public class ParaTechSshClient {

    private Session session;

    public synchronized boolean connect(
            String host,
            int port,
            String username,
            String password
    ) {
        disconnect();

        try {
            if (host == null || host.trim().isEmpty()) {
                return false;
            }

            if (username == null || username.trim().isEmpty()) {
                return false;
            }

            if (port < 1 || port > 65535) {
                return false;
            }

            JSch jsch = new JSch();

            Session newSession = jsch.getSession(
                username.trim(),
                host.trim(),
                port
            );

            newSession.setPassword(password);

            java.util.Properties config = new java.util.Properties();
            config.put("StrictHostKeyChecking", "yes");

            newSession.setConfig(config);
            newSession.setTimeout(15000);
            newSession.connect(15000);

            session = newSession;
            return session.isConnected();

        } catch (Exception e) {
            disconnect();
            return false;
        }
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
}
