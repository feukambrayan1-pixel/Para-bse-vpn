package com.paratechvpn.app;

import com.jcraft.jsch.Session;

public final class SshConnectionMonitor {

    private SshConnectionMonitor() {}

    public static boolean check(Session session) {
        if (session == null) {
            SshSessionStatus.setState(SshConnectionState.DISCONNECTED);
            return false;
        }

        boolean connected = session.isConnected();

        SshSessionStatus.setState(
            connected
                ? SshConnectionState.CONNECTED
                : SshConnectionState.DISCONNECTED
        );

        return connected;
    }
}
