package com.paratechvpn.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class VpnStatus {
    private static final String PREFS = "paratech_vpn_status";
    private static final String KEY_CONNECTED = "connected";

    private VpnStatus() {}

    public static void setConnected(Context context, boolean connected) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONNECTED, connected)
            .apply();
    }

    // PARA_TECH_STATUS_LABEL_V1
    public static String getStatusLabel(Context context) {
        return isConnected(context) ? "INTERFACE VPN ACTIVE" : "DÉCONNECTÉ";
    }

    public static boolean isConnected(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_CONNECTED, false);
    }

    public static void setError(Context context, String error) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("last_error", error == null ? "" : error).apply();
    }

    public static String getError(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("last_error", "");
    }

}
