package com.paratechvpn.app;

import android.content.Context;
import android.util.Base64;

import com.jcraft.jsch.HostKey;
import com.jcraft.jsch.HostKeyRepository;
import com.jcraft.jsch.UserInfo;

import java.security.MessageDigest;

public final class SshHostKeyStore {

    private static final String PREFS = "para_tech_ssh_host_keys";

    private SshHostKeyStore() {}

    private static String alias(String host, int port) {
        return host.trim().toLowerCase() + ":" + port;
    }

    public static void trustFingerprint(
            Context context,
            String host,
            int port,
            String fingerprint
    ) {
        if (host == null || host.trim().isEmpty()
                || port < 1 || port > 65535
                || fingerprint == null
                || !fingerprint.trim().startsWith("SHA256:")) {
            throw new IllegalArgumentException("Empreinte SHA-256 invalide.");
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(alias(host, port), fingerprint.trim())
            .commit();
    }

    public static String getFingerprint(
            Context context,
            String host,
            int port
    ) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(alias(host, port), null);
    }

    private static String normalize(String fingerprint) {
        if (fingerprint == null) return "";
        return fingerprint.trim().replace("=", "");
    }

    public static HostKeyRepository createRepository(
            Context context,
            String host,
            int port
    ) {
        final String expected =
            normalize(getFingerprint(context, host, port));

        return new HostKeyRepository() {

            @Override
            public int check(String receivedHost, byte[] key) {
                if (expected.isEmpty() || key == null) {
                    return NOT_INCLUDED;
                }

                try {
                    byte[] digest = MessageDigest.getInstance("SHA-256")
                        .digest(key);

                    String actual = "SHA256:" +
                        Base64.encodeToString(digest, Base64.NO_WRAP);

                    actual = normalize(actual);

                    return actual.equals(expected) ? OK : CHANGED;

                } catch (Exception e) {
                    return CHANGED;
                }
            }

            @Override
            public void add(HostKey hostkey, UserInfo ui) {}

            @Override
            public void remove(String host, String type) {}

            @Override
            public void remove(String host, String type, byte[] key) {}

            @Override
            public HostKey[] getHostKey() {
                return new HostKey[0];
            }

            @Override
            public HostKey[] getHostKey(String host, String type) {
                return new HostKey[0];
            }

            @Override
            public String getKnownHostsRepositoryID() {
                return "PARA-TECH-VPN";
            }
        };
    }
}
