package com.paratechvpn.app;

import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;

public final class SshConnectionManager {

    private SshConnectionManager() {}

    public static Session connect(
            String host,
            int port,
            String username,
            String password,
            String knownHostsFile
    ) throws Exception {

        if (host == null || username == null ||
                password == null || knownHostsFile == null) {
            throw new IllegalArgumentException("Paramètres manquants");
        }

        JSch jsch = new JSch();
        jsch.setKnownHosts(knownHostsFile);

        Session session = jsch.getSession(username, host, port);
        session.setPassword(password);
        session.setConfig("StrictHostKeyChecking", "yes");
        session.connect(15000);

        return session;
    }

    public static void disconnect(Session session) {
        if (session != null && session.isConnected()) {
            session.disconnect();
        }
    }
}
