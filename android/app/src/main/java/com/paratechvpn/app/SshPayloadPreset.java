package com.paratechvpn.app;

public final class SshPayloadPreset {
    public static final String NAME = "Orange";
    public static final String SERVER = "senvpn.surflab.space";
    public static final int SSH_PORT = 80;
    public static final int LOCAL_PORT = 2222;
    public static final String PROTOCOL = "SSH";
    public static final String USERNAME = "bossss22";

    public static final String PAYLOAD =
        "CONNECT [host]:[port] HTTP/1.1[crlf]" +
        "Host: [host]:[port][crlf]" +
        "Proxy-Connection: Keep-Alive[crlf][crlf]";

    private SshPayloadPreset() {}
}
