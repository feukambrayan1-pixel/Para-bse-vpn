package com.paratechvpn.app;

import android.content.Context;
import android.content.SharedPreferences;

public class VpnProfileManager {

    private static final String PREFS = "para_tech_profiles";

    public static void save(Context context, VpnProfile profile) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        prefs.edit()
            .putString("name", profile.getName())
            .putString("server", profile.getServer())
            .putInt("port", profile.getPort())
            .putString("username", profile.getUsername())
            .apply();
    }

    public static VpnProfile load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        String server = prefs.getString("server", "");
        if (server.isEmpty()) {
            return null;
        }

        return new VpnProfile(
            prefs.getString("name", "Mon serveur"),
            server,
            prefs.getInt("port", 22),
            prefs.getString("username", "")
        );
    }

    public static void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply();
    }
}
