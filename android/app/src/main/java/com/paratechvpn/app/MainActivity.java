package com.paratechvpn.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import android.text.InputType;

public class MainActivity extends Activity {

    private LinearLayout root, content, navigation;
    private String currentPage = "ACCUEIL";

    private final int bg = Color.rgb(7, 16, 34);
    private final int panel = Color.rgb(17, 34, 61);
    private final int blue = Color.rgb(0, 174, 255);
    private final int white = Color.WHITE;
    private final int muted = Color.rgb(170, 185, 205);

    private EditText profileName, host, port, username, password;
    private EditText payloadText;
    private TextView savedProfile, savedPayload;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(7, 16, 34));
        getWindow().setNavigationBarColor(Color.rgb(7, 16, 34));
        openPage("ACCUEIL");
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView label(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(8, 12, 8, 12);
        return t;
    }

    private void card(String title, String detail) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(15, 12, 15, 12);
        box.setBackground(rounded(panel, 18));
        TextView h = label(title, 16, white);
        h.setTypeface(null, Typeface.BOLD);
        box.addView(h);
        box.addView(label(detail, 13, muted));
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 7, 0, 7);
        content.addView(box, lp);
    }

    private EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setTextColor(white);
        e.setHintTextColor(muted);
        e.setTextSize(14);
        e.setInputType(type);
        e.setPadding(14, 10, 14, 10);
        e.setBackground(rounded(panel, 14));
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 6, 0, 6);
        content.addView(e, lp);
        return e;
    }

    private Button action(String title) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(white);
        b.setTextSize(14);
        b.setTypeface(null, Typeface.BOLD);
        b.setBackground(rounded(blue, 16));
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 10, 0, 10);
        content.addView(b, lp);
        return b;
    }

    private void openPage(String page) {
        currentPage = page;

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 16, 16, 12);
        root.setBackgroundColor(bg);

        TextView header = label("PARA TECH VPN", 23, blue);
        header.setGravity(Gravity.CENTER);
        header.setTypeface(null, Typeface.BOLD);
        root.addView(header);

        TextView sub = label(page, 12, muted);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 12, 0, 12);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        buildPage(page);
        buildNavigation();
        root.addView(navigation);
        setContentView(root);
    }

    private void buildPage(String page) {
        if (page.equals("ACCUEIL")) {
            content.addView(label("Bienvenue sur PARA TECH VPN", 21, white));
            card("Statut", "● DÉCONNECTÉ");
            card("Mode", "Interface de configuration");
            card("Version", "1.0.0");
        } else if (page.equals("PROFILS")) {
            buildProfileForm();
        } else if (page.equals("PAYLOAD")) {
            buildPayloadForm();
        } else if (page.equals("JOURNAL")) {
            content.addView(label("Historique", 21, white));
            card("Activité", "Aucune connexion enregistrée.");
        } else {
            content.addView(label("Paramètres", 21, white));
            card("Apparence", "PARA TECH VPN");
            card("Version", "1.0.0");
            card("Informations", "Application en mode interface.");
        }
    }

    private void buildProfileForm() {
        content.addView(label("NOUVEAU PROFIL", 20, white));

        profileName = field("Nom du profil", InputType.TYPE_CLASS_TEXT);
        host = field("Adresse du serveur (facultatif)",
            InputType.TYPE_CLASS_TEXT);
        port = field("Port", InputType.TYPE_CLASS_NUMBER);
        username = field("Nom d'utilisateur",
            InputType.TYPE_CLASS_TEXT);
        password = field("Mot de passe",
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD);

        savedProfile = label("", 13, blue);
        content.addView(savedProfile);

        LinearLayout profileList = new LinearLayout(this);
        profileList.setOrientation(LinearLayout.VERTICAL);
        content.addView(profileList);

        Runnable refreshProfiles = () -> {
            profileList.removeAllViews();
            org.json.JSONArray profiles =
                LocalProfileStore.getProfiles(this);

            for (int i = 0; i < profiles.length(); i++) {
                org.json.JSONObject item = profiles.optJSONObject(i);
                if (item == null) continue;

                String name = item.optString("name");
                String details = item.optString("host") + " : "
                    + item.optString("port");

                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(8, 8, 8, 8);

                TextView info = label(name + "\n" + details, 13, white);
                info.setLayoutParams(
                    new LinearLayout.LayoutParams(0, -2, 1)
                );
                row.addView(info);

                Button delete = new Button(this);
                delete.setText("SUPPRIMER");
                delete.setTextSize(9);
                delete.setOnClickListener(v -> {
                    LocalProfileStore.deleteProfile(this, name);
                    refreshProfiles.run();
                });
                row.addView(delete);

                profileList.addView(row);
            }
        };

        action("ENREGISTRER LE PROFIL").setOnClickListener(v -> {
            String name = profileName.getText().toString().trim();
            if (name.isEmpty()) {
                profileName.setError("Entrez un nom de profil");
                return;
            }

            boolean ok = LocalProfileStore.saveProfile(
                this,
                name,
                host.getText().toString().trim(),
                port.getText().toString().trim(),
                username.getText().toString().trim()
            );

            savedProfile.setText(ok
                ? "Profil enregistré sur ce téléphone."
                : "Erreur pendant l'enregistrement.");
            refreshProfiles.run();
        });

        refreshProfiles.run();
    }

    private void buildPayloadForm() {
        content.addView(label("CONFIGURATION PAYLOAD", 20, white));
        Button filesButton = new Button(this);
        filesButton.setText("GESTIONNAIRE DE FICHIERS .NPV");
        filesButton.setOnClickListener(v -> {
            startActivity(new android.content.Intent(
                this, NpvFilesActivity.class
            ));
        });
        content.addView(filesButton);


        payloadText = field("Saisissez votre Payload",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        payloadText.setSingleLine(false);
        payloadText.setMinLines(5);
        payloadText.setGravity(Gravity.TOP | Gravity.START);

        payloadText.setText(LocalProfileStore.loadPayload(this));

        savedPayload = label("", 13, blue);
        content.addView(savedPayload);

        action("ENREGISTRER LE PAYLOAD").setOnClickListener(v -> {
            String value = payloadText.getText().toString().trim();
            if (value.isEmpty()) {
                payloadText.setError("Saisissez un Payload");
                return;
            }

            boolean ok = LocalProfileStore.savePayload(this, value);
            savedPayload.setText(ok
                ? "Payload enregistré sur ce téléphone."
                : "Erreur pendant l'enregistrement.");
        });
    }

    private void buildNavigation() {
        navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER);
        navigation.setBackground(rounded(panel, 18));

        String[] pages = {
            "ACCUEIL", "PROFILS", "PAYLOAD", "JOURNAL", "PLUS"
        };

        for (String item : pages) {
            String destination =
                item.equals("PLUS") ? "PARAMÈTRES" : item;
            TextView tab = label(item, 9,
                currentPage.equals(destination) ? blue : muted);
            tab.setGravity(Gravity.CENTER);
            tab.setOnClickListener(v -> openPage(destination));
            navigation.addView(tab,
                new LinearLayout.LayoutParams(0, 58, 1));
        }
    }
}
