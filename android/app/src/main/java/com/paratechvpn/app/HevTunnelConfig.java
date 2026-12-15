package com.paratechvpn.app;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public final class HevTunnelConfig {

    private HevTunnelConfig() {
    }

    // PARA_TECH_HEV_CONFIG_V1
    public static File create(Context context, int socksPort)
            throws IOException {

        if (context == null) {
            throw new IllegalArgumentException("Contexte Android absent.");
        }

        if (socksPort < 1024 || socksPort > 65535) {
            throw new IllegalArgumentException("Port SOCKS5 invalide.");
        }

        String yaml =
            "tunnel:\n" +
            "  name: tun0\n" +
            "  mtu: 1500\n" +
            "  multi-queue: false\n" +
            "  ipv4: 10.10.0.2\n" +
            "  ipv6: ''\n" +
            "  icmp: 'off'\n" +
            "\n" +
            "socks5:\n" +
            "  address: 127.0.0.1\n" +
            "  port: " + socksPort + "\n" +
            "  udp: 'tcp'\n" +
            "\n" +
            "misc:\n" +
            "  connect-timeout: 15000\n" +
            "  tcp-read-write-timeout: 300000\n" +
            "  udp-read-write-timeout: 60000\n" +
            "  log-level: warn\n";

        File config = new File(
            context.getFilesDir(),
            "para-hev-tunnel.yml"
        );

        try (FileOutputStream output =
                 new FileOutputStream(config, false)) {
            output.write(yaml.getBytes("UTF-8"));
            output.flush();
        }

        return config;
    }
}
