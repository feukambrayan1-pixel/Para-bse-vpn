package com.paratechvpn.app;

public class SshConnectionConfig {

    private final String host;
    private final int port;
    private final String username;

    public SshConnectionConfig(String host, int port, String username) {
        this.host = host;
        this.port = port;
        this.username = username;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getUsername() {
        return username;
    }

    public boolean isValid() {
        return host != null
            && !host.trim().isEmpty()
            && port >= 1
            && port <= 65535
            && username != null
            && !username.trim().isEmpty();
    }
}
