package com.paratechvpn.app;

public class VpnProfile {
    private String name;
    private String server;
    private int port;
    private String username;

    public VpnProfile(String name, String server, int port, String username) {
        this.name = name;
        this.server = server;
        this.port = port;
        this.username = username;
    }

    public String getName() {
        return name;
    }

    public String getServer() {
        return server;
    }

    public int getPort() {
        return port;
    }

    public String getUsername() {
        return username;
    }
}
