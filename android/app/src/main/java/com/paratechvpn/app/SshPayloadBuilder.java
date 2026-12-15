package com.paratechvpn.app;

import java.util.regex.Pattern;

public final class SshPayloadBuilder {

    private static final Pattern VALID_HOST =
        Pattern.compile("^[a-zA-Z0-9.-]+$");

    private SshPayloadBuilder() {}

    public static String build(String host, int port) {
        if (host == null || !VALID_HOST.matcher(host.trim()).matches()
                || port < 1 || port > 65535) {
            throw new IllegalArgumentException("Serveur ou port invalide");
        }

        return SshPayloadPreset.PAYLOAD
            .replace("[host]", host.trim())
            .replace("[port]", String.valueOf(port))
            .replace("[crlf]", "\r\n");
    }
}
