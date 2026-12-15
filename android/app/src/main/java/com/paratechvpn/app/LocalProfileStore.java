package com.paratechvpn.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

public class LocalProfileStore {

    private static final String PREFS = "para_tech_local_data";
    private static final String PROFILES = "profiles";
    private static final String PAYLOAD = "payload";

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static JSONArray getProfiles(Context context) {
        try {
            return new JSONArray(
                prefs(context).getString(PROFILES, "[]")
            );
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static boolean saveProfile(
        Context context, String name, String host,
        String port, String username
    ) {
        try {
            JSONArray old = getProfiles(context);
            JSONArray updated = new JSONArray();
            JSONObject profile = new JSONObject();

            profile.put("name", name);
            profile.put("host", host);
            profile.put("port", port);
            profile.put("username", username);

            for (int i = 0; i < old.length(); i++) {
                JSONObject item = old.getJSONObject(i);
                if (!name.equals(item.optString("name"))) {
                    updated.put(item);
                }
            }

            updated.put(profile);

            return prefs(context).edit()
                .putString(PROFILES, updated.toString())
                .commit();

        } catch (Exception e) {
            return false;
        }
    }

    public static boolean deleteProfile(Context context, String name) {
        try {
            JSONArray old = getProfiles(context);
            JSONArray updated = new JSONArray();

            for (int i = 0; i < old.length(); i++) {
                JSONObject item = old.getJSONObject(i);
                if (!name.equals(item.optString("name"))) {
                    updated.put(item);
                }
            }

            return prefs(context).edit()
                .putString(PROFILES, updated.toString())
                .commit();

        } catch (Exception e) {
            return false;
        }
    }

    public static boolean savePayload(Context context, String value) {
        return prefs(context).edit()
            .putString(PAYLOAD, value)
            .commit();
    }

    public static String loadPayload(Context context) {
        return prefs(context).getString(PAYLOAD, "");
    }
}
