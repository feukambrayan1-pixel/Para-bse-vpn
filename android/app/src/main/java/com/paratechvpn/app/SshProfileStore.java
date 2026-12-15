package com.paratechvpn.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

public final class SshProfileStore {
    private static final String ALIAS = "PARA_TECH_SSH_PROFILE_KEY";
    private static final String PREFS = "para_tech_ssh_profile";

    private SshProfileStore() {}

    private static SecretKey getKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);

        if (ks.containsAlias(ALIAS)) {
            return ((KeyStore.SecretKeyEntry)
                ks.getEntry(ALIAS, null)).getSecretKey();
        }

        KeyGenerator generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");

        generator.init(new KeyGenParameterSpec.Builder(
            ALIAS,
            KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build());

        return generator.generateKey();
    }

    public static void save(Context context, String host,
            String port, String username, String password) throws Exception {

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getKey());

        byte[] encrypted = cipher.doFinal(
            password.getBytes(StandardCharsets.UTF_8));

        SharedPreferences prefs = context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE);

        boolean ok = prefs.edit()
            .putString("host", host)
            .putString("port", port)
            .putString("username", username)
            .putString("password", Base64.encodeToString(
                encrypted, Base64.NO_WRAP))
            .putString("iv", Base64.encodeToString(
                cipher.getIV(), Base64.NO_WRAP))
            .commit();

        if (!ok) throw new Exception("Échec de sauvegarde");
    }

    public static String[] load(Context context) throws Exception {
        SharedPreferences prefs = context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE);

        String encrypted = prefs.getString("password", null);
        String iv = prefs.getString("iv", null);

        if (encrypted == null || iv == null) {
            return new String[]{"", "", "", ""};
        }

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, getKey(),
            new GCMParameterSpec(128,
                Base64.decode(iv, Base64.NO_WRAP)));

        String password = new String(cipher.doFinal(
            Base64.decode(encrypted, Base64.NO_WRAP)),
            StandardCharsets.UTF_8);

        return new String[]{
            prefs.getString("host", ""),
            prefs.getString("port", ""),
            prefs.getString("username", ""),
            password
        };
    }
}
