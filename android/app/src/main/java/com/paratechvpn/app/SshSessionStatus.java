package com.paratechvpn.app;

public final class SshSessionStatus {

    private static volatile SshConnectionState state =
            SshConnectionState.DISCONNECTED;

    private SshSessionStatus() {}

    public static synchronized void setState(SshConnectionState newState) {
        if (newState != null) {
            state = newState;
        }
    }

    public static SshConnectionState getState() {
        return state;
    }

    public static boolean isConnected() {
        return state == SshConnectionState.CONNECTED;
    }

    public static synchronized void reset() {
        state = SshConnectionState.DISCONNECTED;
    }
}
