package com.paratechvpn.app;

import android.content.Context;

import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;

import java.util.Properties;

public class ParaTechSshClient {

    private Session session;

    public synchronized boolean connectSaved(Context context) {
        try {
            String host = SshConfigStore.getHost(context);
            int port = SshConfigStore.getPort(context);
            String username = SshConfigStore.getUsername(context);
            String password = SshConfigStore.getPassword(context);

            if (password == null || password.isEmpty()) {
                return false;
            }

            return connect(host, port, username, password);

        } catch (Exception e) {
            disconnect();
            return false;
        }
    }

    public synchronized boolean connect(
            String host,
            int port,
            String username,
            String password
    ) {
        disconnect();

        Session newSession = null;

        try {
            if (host == null || host.trim().isEmpty()
                    || username == null || username.trim().isEmpty()
                    || password == null || password.isEmpty()
                    || port < 1 || port > 65535) {
                return false;
            }

            JSch jsch = new JSch();

            newSession = jsch.getSession(
                username.trim(),
                host.trim(),
                port
            );

            newSession.setPassword(password);

            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "yes");
            newSession.setConfig(config);
            newSession.setTimeout(15000);

            newSession.connect(15000);

            if (!newSession.isConnected()) {
                newSession.disconnect();
                return false;
            }

            session = newSession;
            return true;

        } catch (Exception e) {
            if (newSession != null) {
                newSession.disconnect();
            }
            session = null;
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
