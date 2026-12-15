package com.paratechvpn.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.security.KeyStore;

public class SecureCredentials {

    private static final String STORE = "para_secure_credentials";
    private static final String KEY_ALIAS = "PARA_TECH_VPN_KEY";

    private static SecretKey getKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            return ((KeyStore.SecretKeyEntry)
                keyStore.getEntry(KEY_ALIAS, null)).getSecretKey();
        }

        KeyGenerator generator =
            KeyGenerator.getInstance("AES", "AndroidKeyStore");

        generator.init(
            new android.security.keystore.KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT |
                android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            )
            .setBlockModes("GCM")
            .setEncryptionPaddings("NoPadding")
            .setRandomizedEncryptionRequired(true)
            .build()
        );

        return generator.generateKey();
    }

    public static void save(Context context, String password)
            throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getKey());

        byte[] encrypted = cipher.doFinal(
            password.getBytes(StandardCharsets.UTF_8)
        );

        String iv = Base64.encodeToString(
            cipher.getIV(), Base64.NO_WRAP
        );

        String data = Base64.encodeToString(
            encrypted, Base64.NO_WRAP
        );

        SharedPreferences prefs =
            context.getSharedPreferences(STORE, Context.MODE_PRIVATE);

        prefs.edit()
            .putString("iv", iv)
            .putString("password", data)
            .apply();
    }

    public static String load(Context context) throws Exception {
        SharedPreferences prefs =
            context.getSharedPreferences(STORE, Context.MODE_PRIVATE);

        String iv = prefs.getString("iv", null);
        String data = prefs.getString("password", null);

        if (iv == null || data == null) return null;

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(
            Cipher.DECRYPT_MODE,
            getKey(),
            new GCMParameterSpec(128,
                Base64.decode(iv, Base64.NO_WRAP))
        );

        byte[] decrypted = cipher.doFinal(
            Base64.decode(data, Base64.NO_WRAP)
        );

        return new String(decrypted, StandardCharsets.UTF_8);
    }

    public static void clear(Context context) {
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply();
    }
}
