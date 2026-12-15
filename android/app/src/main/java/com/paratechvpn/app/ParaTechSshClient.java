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

            String fingerprint =
                SshHostKeyStore.getFingerprint(context, host, port);

            if (fingerprint == null || fingerprint.isEmpty()) {
                return false;
            }

            return connectVerified(
                context, host, port, username, password
            );

        } catch (Exception e) {
            disconnect();
            return false;
        }
    }

    private synchronized boolean connectVerified(
            Context context,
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

            jsch.setHostKeyRepository(
                SshHostKeyStore.createRepository(context, host, port)
            );

            newSession = jsch.getSession(
                username.trim(), host.trim(), port
            );

            newSession.setPassword(password);

            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "yes");
            config.put("HostKeyAlias",
                host.trim().toLowerCase() + ":" + port);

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

    // Connexion sans empreinte vérifiée interdite.
    public synchronized boolean connect(
            String host,
            int port,
            String username,
            String password
    ) {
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
}
