package com.paratechvpn.app;

import android.content.Context;
import android.content.SharedPreferences;

public class VpnConnectionManager {

    private static final String PREFS = "para_vpn_connection";

    public static void setState(Context context, VpnConnectionState state) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("state", state.name())
            .apply();
    }

    public static VpnConnectionState getState(Context context) {
        String value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("state", VpnConnectionState.DISCONNECTED.name());

        try {
            return VpnConnectionState.valueOf(value);
        } catch (IllegalArgumentException e) {
            return VpnConnectionState.DISCONNECTED;
        }
    }

    public static void reset(Context context) {
        setState(context, VpnConnectionState.DISCONNECTED);
    }
}
