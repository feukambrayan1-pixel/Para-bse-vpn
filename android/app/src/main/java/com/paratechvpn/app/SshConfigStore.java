package com.paratechvpn.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class SshConfigStore {

    private static final String PREFS = "para_tech_ssh_secure";
    private static final String ALIAS = "PARA_TECH_SSH_AES_KEY";

    private SshConfigStore() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static SecretKey getKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);

        if (keyStore.containsAlias(ALIAS)) {
            return (SecretKey) keyStore.getKey(ALIAS, null);
        }

        KeyGenerator generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        );

        generator.init(
            new KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
            )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        );

        return generator.generateKey();
    }

    public static void save(
        Context context,
        String host,
        int port,
        String username,
        String password
    ) throws Exception {

        SharedPreferences p = prefs(context);

        if (host == null || host.trim().isEmpty()
                || username == null || username.trim().isEmpty()
                || port < 1 || port > 65535) {
            throw new IllegalArgumentException("Paramètres SSH invalides.");
        }

        SharedPreferences.Editor editor = p.edit();

        editor.putString("host", host.trim());
        editor.putInt("port", port);
        editor.putString("username", username.trim());

        if (password != null && !password.isEmpty()) {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, getKey());

            byte[] encrypted = cipher.doFinal(
                password.getBytes("UTF-8")
            );

            editor.putString(
                "password_data",
                Base64.encodeToString(encrypted, Base64.NO_WRAP)
            );

            editor.putString(
                "password_iv",
                Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP)
            );
        } else if (!p.contains("password_data")) {
            throw new IllegalArgumentException("Saisis un mot de passe SSH.");
        }

        if (!editor.commit()) {
            throw new IllegalStateException("Échec de sauvegarde.");
        }
    }

    public static String getHost(Context context) {
        return prefs(context).getString("host", SshPayloadPreset.SERVER);
    }

    public static int getPort(Context context) {
        return prefs(context).getInt("port", SshPayloadPreset.SSH_PORT);
    }

    public static String getUsername(Context context) {
        return prefs(context).getString("username", SshPayloadPreset.USERNAME);
    }

    public static String getPassword(Context context) throws Exception {
        SharedPreferences p = prefs(context);

        String data = p.getString("password_data", null);
        String iv = p.getString("password_iv", null);

        if (data == null || iv == null) {
            return null;
        }

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(
            Cipher.DECRYPT_MODE,
            getKey(),
            new GCMParameterSpec(
                128,
                Base64.decode(iv, Base64.NO_WRAP)
            )
        );

        byte[] decrypted = cipher.doFinal(
            Base64.decode(data, Base64.NO_WRAP)
        );

        return new String(decrypted, "UTF-8");
    }
}
