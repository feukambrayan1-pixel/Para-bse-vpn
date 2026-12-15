package com.paratechvpn.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import android.text.InputType;
import android.os.Handler;
import android.os.Looper;

public class MainActivity extends Activity {

    private LinearLayout root, content, navigation;
    private String currentPage = "ACCUEIL";

    // PARA_TECH_THEME_V1
    private int bg = Color.rgb(7, 16, 34);
    private int panel = Color.rgb(17, 34, 61);
    private int blue = Color.rgb(0, 174, 255);
    private int white = Color.WHITE;
    private int muted = Color.rgb(170, 185, 205);

    private void applyThemeColors() {
        boolean dark = getSharedPreferences(
            "para_tech_settings", MODE_PRIVATE
        ).getBoolean("dark_theme", true);

        if (dark) {
            bg = Color.rgb(7, 16, 34);
            panel = Color.rgb(17, 34, 61);
            blue = Color.rgb(0, 174, 255);
            white = Color.WHITE;
            muted = Color.rgb(170, 185, 205);
        } else {
            bg = Color.rgb(245, 248, 252);
            panel = Color.rgb(225, 234, 245);
            blue = Color.rgb(0, 105, 190);
            white = Color.rgb(20, 35, 55);
            muted = Color.rgb(85, 105, 125);
        }
    }

    private EditText profileName, host, port, username, password;
    private EditText payloadText;
    private TextView savedProfile, savedPayload;

    // PARA_TECH_PROFILE_TRANSFER_V1
    private static final int REQUEST_EXPORT_PROFILE = 1601;
    private static final int REQUEST_IMPORT_PROFILE = 1602;
    private org.json.JSONObject pendingProfileExport;
    // PARA_TECH_HISTORY_V1
    private void saveHistory(String event, String profile, long duration) {
        android.content.SharedPreferences prefs =
            getSharedPreferences("para_tech_history", MODE_PRIVATE);

        String raw = prefs.getString("history", "[]");

        try {
            org.json.JSONArray history = new org.json.JSONArray(raw);
            org.json.JSONObject entry = new org.json.JSONObject();

            entry.put("event", event);
            entry.put("profile", profile);
            entry.put("time", System.currentTimeMillis());
            entry.put("duration", duration);

            org.json.JSONArray updated = new org.json.JSONArray();
            updated.put(entry);

            for (int i = 0; i < history.length() && i < 99; i++) {
                updated.put(history.getJSONObject(i));
            }

            prefs.edit().putString("history", updated.toString()).apply();

        } catch (Exception e) {
            android.widget.Toast.makeText(this,
                "Erreur historique", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void clearHistory() {
        getSharedPreferences("para_tech_history", MODE_PRIVATE)
            .edit().remove("history").apply();
        buildHistoryPage();
    }

    private void buildHistoryPage() {
        content.addView(label("HISTORIQUE DES ACTIVITÉS", 20, white));

        Button clear = action("EFFACER L'HISTORIQUE");
        clear.setOnClickListener(v -> new android.app.AlertDialog.Builder(this)
            .setTitle("Effacer l'historique ?")
            .setMessage("Cette opération est irréversible.")
            .setNegativeButton("ANNULER", null)
            .setPositiveButton("EFFACER", (dialog, which) -> clearHistory())
            .show());

        String raw = getSharedPreferences(
            "para_tech_history", MODE_PRIVATE
        ).getString("history", "[]");

        try {
            org.json.JSONArray history = new org.json.JSONArray(raw);

            if (history.length() == 0) {
                content.addView(label("Aucune activité enregistrée.", 14, muted));
            }

            for (int i = 0; i < history.length(); i++) {
                org.json.JSONObject item = history.getJSONObject(i);

                String event = item.optString("event");
                String profile = item.optString("profile", "Aucun profil");
                long time = item.optLong("time");
                long duration = item.optLong("duration");

                String date = new java.text.SimpleDateFormat(
                    "dd/MM/yyyy HH:mm:ss",
                    java.util.Locale.getDefault()
                ).format(new java.util.Date(time));

                String details = "Profil : " + profile
                    + "\\nDate : " + date;

                if ("DÉCONNEXION".equals(event)) {
                    details += "\\nDurée : " + formatDuration(duration);
                }

                card(event, details);
            }

        } catch (Exception e) {
            content.addView(label("Impossible de lire l'historique.", 14, muted));
        }
    }

    private String formatDuration(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long sec = seconds % 60;

        return String.format(
            java.util.Locale.getDefault(),
            "%02d:%02d:%02d", h, m, sec
        );
    }


    // PARA_TECH_CONNECTION_UI_V1
    private boolean isConnected = false;
    private String activeProfileName = "Aucun profil";

    private long connectionStart = 0;
    private TextView connectionStatus, connectionTimer, selectedProfile;
    private Button connectionButton;
    private final Handler connectionHandler = new Handler(Looper.getMainLooper());
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (isConnected && connectionTimer != null) {
                long seconds = (System.currentTimeMillis() - connectionStart) / 1000;
                long hours = seconds / 3600;
                long minutes = (seconds % 3600) / 60;
                long remaining = seconds % 60;
                connectionTimer.setText(String.format(
                    java.util.Locale.getDefault(),
                    "%02d:%02d:%02d", hours, minutes, remaining
                ));
                connectionHandler.postDelayed(this, 1000);
            }
        }
    };


    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            applyThemeColors();
            getWindow().setStatusBarColor(Color.rgb(7, 16, 34));
            getWindow().setNavigationBarColor(Color.rgb(7, 16, 34));
            openPage("ACCUEIL");
        } catch (Throwable error) {
            android.util.Log.e("PARA_TECH_STARTUP",
                "Erreur pendant le démarrage", error);

            String message = error.getClass().getSimpleName()
                + ": " + String.valueOf(error.getMessage());

            android.widget.TextView diagnostic =
                new android.widget.TextView(this);
            diagnostic.setText("PARA TECH VPN\n\nERREUR AU DÉMARRAGE\n\n"
                + message);
            diagnostic.setTextSize(16);
            diagnostic.setTextColor(Color.WHITE);
            diagnostic.setPadding(24, 40, 24, 40);
            diagnostic.setBackgroundColor(Color.rgb(7, 16, 34));
            setContentView(diagnostic);

            android.widget.Toast.makeText(this, message,
                android.widget.Toast.LENGTH_LONG).show();
        }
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
            buildConnectionPage();
        } else if (page.equals("PROFILS")) {
            buildProfileForm();
        } else if (page.equals("PAYLOAD")) {
            buildPayloadForm();
        } else if (page.equals("JOURNAL")) {
            buildHistoryPage();
        } else {
            buildSettingsPage();
        }
    }



    // PARA_TECH_SETTINGS_V1
    private void buildSettingsPage() {
        content.addView(label("PARAMÈTRES", 22, white));

          // PARA_TECH_SSH_SETTINGS_ACCESS_V1
          Button sshSettingsButton = action("PARAMÈTRES SSH");
          sshSettingsButton.setOnClickListener(v ->
              startActivity(new android.content.Intent(
                  this, SshSettingsActivity.class
              ))
          );


        android.content.SharedPreferences prefs =
            getSharedPreferences("para_tech_settings", MODE_PRIVATE);

        Switch notifications = new Switch(this);
        notifications.setText("Notifications");
        notifications.setTextColor(white);
        notifications.setChecked(prefs.getBoolean("notifications", true));
        notifications.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("notifications", checked).apply();
            Toast.makeText(this,
                checked ? "Notifications activées" : "Notifications désactivées",
                Toast.LENGTH_SHORT).show();
        });
        content.addView(notifications);

        Switch dark = new Switch(this);
        dark.setText("Thème sombre");
        dark.setTextColor(white);
        dark.setChecked(prefs.getBoolean("dark_theme", true));
        dark.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("dark_theme", checked).apply();
            applyThemeColors();
            openPage("PLUS");
        });
        content.addView(dark);

        card("PARA TECH VPN", "Version 1.0.0");
        card("Informations",
            "Application Android de gestion locale des profils et configurations.");

        Button reset = action("RÉINITIALISER LES PARAMÈTRES");
        reset.setOnClickListener(v ->
            new android.app.AlertDialog.Builder(this)
                .setTitle("Réinitialisation")
                .setMessage("Remettre les préférences par défaut ?")
                .setNegativeButton("ANNULER", null)
                .setPositiveButton("CONFIRMER", (dialog, which) -> {
                    prefs.edit().clear().apply();
                    openPage("PLUS");
                })
                .show()
        );

        // PARA_TECH_SETTINGS_ABOUT_V1
        TextView aboutTitle = label("À PROPOS", 18, white);
        content.addView(aboutTitle);

        TextView aboutInfo = label(
            "PARA TECH VPN\\nVersion 1.0.0\\nGestion locale des profils et configurations.",
            14, muted
        );
        aboutInfo.setPadding(14, 14, 14, 14);
        aboutInfo.setBackground(rounded(panel, 18));
        content.addView(aboutInfo);
    }

    private void buildConnectionPage() {
        // PARA_TECH_HOME_V2
        TextView welcome = label("PARA TECH VPN", 25, blue);
        welcome.setGravity(Gravity.CENTER);
        welcome.setTypeface(null, Typeface.BOLD);
        content.addView(welcome);

        TextView subtitle = label(
            "PROTECTION • CONFIGURATION • LIBERTÉ",
            11, muted
        );
        subtitle.setGravity(Gravity.CENTER);
        content.addView(subtitle);

        content.addView(label("Bienvenue", 19, white));

        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setGravity(Gravity.CENTER);
        statusCard.setPadding(18, 22, 18, 22);
        statusCard.setBackground(rounded(panel, 22));

        connectionStatus = label("", 22, blue);
        connectionStatus.setTypeface(null, Typeface.BOLD);
        connectionStatus.setGravity(Gravity.CENTER);
        statusCard.addView(connectionStatus);

        connectionTimer = label("00:00:00", 30, white);
        connectionTimer.setGravity(Gravity.CENTER);
        statusCard.addView(connectionTimer);

        TextView timerLabel = label("DURÉE DE SESSION", 11, muted);
        timerLabel.setGravity(Gravity.CENTER);
        statusCard.addView(timerLabel);

        content.addView(statusCard);

        connectionButton = action("");
        connectionButton.setOnClickListener(v -> toggleConnection());

        selectedProfile = label("Profil : aucun profil sélectionné", 14, muted);
        content.addView(selectedProfile);

        // PARA_TECH_HOME_NPV_SELECTION_V1
        String selectedNpv = getSharedPreferences("para_npv_files", MODE_PRIVATE)
            .getString("selected_config_name", "");
        TextView npvSelectedLabel = label(
            "Configuration NPV : " +
            (selectedNpv.isEmpty() ? "aucune sélectionnée" : selectedNpv + ".npv"),
            14, muted
        );
        content.addView(npvSelectedLabel);

        // PARA_TECH_HOME_SUMMARY_V1
        String profileSummary = LocalProfileStore.getSelectedProfileName(this);
        String npvSummary = getSharedPreferences("para_npv_files", MODE_PRIVATE)
            .getString("selected_config_name", "");

        TextView homeSummary = label(
            "RÉSUMÉ DE VOTRE APPLICATION\n\n" +
            "Profil : " + (profileSummary.isEmpty() ? "Aucun profil sélectionné" : profileSummary) +
            "\nConfiguration : " + (npvSummary.isEmpty() ? "Aucune configuration NPV" : npvSummary + ".npv") +
            "\n\nVos configurations sont conservées sur cet appareil.",
            14, white
        );
        homeSummary.setPadding(18, 18, 18, 18);
        homeSummary.setBackground(rounded(panel, 16));
        content.addView(homeSummary);



        // PARA_TECH_HOME_PROFILE_V3
        String savedName = LocalProfileStore.getSelectedProfileName(this);
        if (!savedName.isEmpty()) {
            selectedProfile.setText("Profil : " + savedName);
        }

        Button changeProfileButton = action("CHANGER DE PROFIL");
        changeProfileButton.setOnClickListener(v -> openPage("PROFILS"));

        Button npvButton = action("MES CONFIGURATIONS NPV");
        npvButton.setOnClickListener(v -> {
            startActivity(new android.content.Intent(
                this, NpvFilesActivity.class
            ));
        });

        Button profilesButton = action("MES PROFILS");
        profilesButton.setOnClickListener(v -> openPage("PROFILS"));

        card("Mode", "Interface de configuration PARA TECH VPN");
        card("Vos configurations", "Gérez vos profils et fichiers .npv depuis votre téléphone.");
        card("Version", "1.0.0");

        refreshConnectionUI();
    }


    // PARA_TECH_REAL_VPN_ACTIVITY_V1
    private static final int REQUEST_VPN_PERMISSION = 1603;
    private boolean isConnecting = false;
    private long vpnConnectStartedAt = 0;

    private final Runnable vpnStatusCheck = new Runnable() {
        @Override
        public void run() {
            checkVpnStatus();
        }
    };

    private void startVpnService() {
        VpnStatus.setConnected(this, false);
        VpnStatus.setError(this, "");
        isConnecting = true;
        vpnConnectStartedAt = System.currentTimeMillis();
        refreshConnectionUI();

        android.content.Intent intent =
            new android.content.Intent(this, ParaTechVpnService.class);
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
            connectionHandler.removeCallbacks(vpnStatusCheck);
            connectionHandler.postDelayed(vpnStatusCheck, 500);
        } catch (Exception e) {
            isConnecting = false;
            Toast.makeText(this, "Démarrage impossible : " + e.getMessage(),
                Toast.LENGTH_LONG).show();
            refreshConnectionUI();
        }
    }

    private void checkVpnStatus() {
        if (VpnStatus.isConnected(this)) {
            isConnecting = false;
            isConnected = true;
            connectionStart = System.currentTimeMillis();
            saveHistory("TUNNEL TECHNIQUE ACTIF", activeProfileName, 0);
            connectionHandler.removeCallbacks(timerRunnable);
            connectionHandler.post(timerRunnable);
            refreshConnectionUI();
            return;
        }

        String error = VpnStatus.getError(this);
        if (!error.isEmpty()) {
            isConnecting = false;
            Toast.makeText(this, "Échec VPN : " + error,
                Toast.LENGTH_LONG).show();
            refreshConnectionUI();
            return;
        }

        if (System.currentTimeMillis() - vpnConnectStartedAt > 60000) {
            isConnecting = false;
            ParaTechVpnService.stopFromActivity(this);
            Toast.makeText(this, "Délai dépassé : tunnel non démarré.",
                Toast.LENGTH_LONG).show();
            refreshConnectionUI();
            return;
        }

        connectionHandler.postDelayed(vpnStatusCheck, 500);
    }

    private void toggleConnection() {
        if (isConnecting) {
            connectionHandler.removeCallbacks(vpnStatusCheck);
            ParaTechVpnService.stopFromActivity(this);
            isConnecting = false;
            refreshConnectionUI();
            return;
        }

        if (!isConnected) {
            org.json.JSONArray profiles = LocalProfileStore.getProfiles(this);
            if (profiles == null || profiles.length() == 0) {
                Toast.makeText(this, "Crée d'abord un profil dans PROFILS.",
                    Toast.LENGTH_LONG).show();
                return;
            }

            org.json.JSONObject profile =
                LocalProfileStore.getSelectedProfile(this);

            if (profile == null) {
                profile = profiles.optJSONObject(profiles.length() - 1);
                if (profile != null) {
                    LocalProfileStore.setSelectedProfile(
                        this, profile.optString("name", "")
                    );
                }
            }

            if (profile == null) {
                Toast.makeText(this, "Profil invalide.",
                    Toast.LENGTH_LONG).show();
                return;
            }

            try {
                activeProfileName = profile.optString("name", "Sans nom");
                String profileHost = profile.optString("host", "").trim();
                String profileUsername = profile.optString("username", "").trim();
                int profilePort = Integer.parseInt(
                    profile.optString("port", "22").trim()
                );

                SshConfigStore.save(
                    this, profileHost, profilePort, profileUsername, null
                );

                if (selectedProfile != null) {
                    selectedProfile.setText("Profil : " + activeProfileName);
                }

                android.content.Intent permission =
                    android.net.VpnService.prepare(this);

                if (permission != null) {
                    startActivityForResult(permission, REQUEST_VPN_PERMISSION);
                } else {
                    startVpnService();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Configuration SSH : " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            }
        } else {
            long duration =
                (System.currentTimeMillis() - connectionStart) / 1000;
            ParaTechVpnService.stopFromActivity(this);
            VpnStatus.setConnected(this, false);
            saveHistory("DÉCONNEXION", activeProfileName, duration);
            isConnected = false;
            connectionHandler.removeCallbacks(timerRunnable);
            connectionTimer.setText("00:00:00");
            refreshConnectionUI();
        }
    }

    private void refreshConnectionUI() {
        if (connectionStatus == null || connectionButton == null) return;

        if (isConnecting) {
            connectionStatus.setText("● CONNEXION EN COURS...");
            connectionStatus.setTextColor(Color.rgb(255, 190, 60));
            connectionButton.setText("ANNULER");
            connectionButton.setBackground(rounded(Color.rgb(190, 120, 35), 16));
        } else if (isConnected) {
            connectionStatus.setText("● TUNNEL TECHNIQUE ACTIF");
            connectionStatus.setTextColor(Color.rgb(50, 220, 130));
            connectionButton.setText("DÉCONNECTER");
            connectionButton.setBackground(rounded(Color.rgb(190, 55, 65), 16));
        } else {
            connectionStatus.setText("● DÉCONNECTÉ");
            connectionStatus.setTextColor(muted);
            connectionButton.setText("CONNECTER");
            connectionButton.setBackground(rounded(blue, 16));
        }
    }

    @Override
    protected void onDestroy() {
        connectionHandler.removeCallbacks(timerRunnable);
        connectionHandler.removeCallbacks(vpnStatusCheck);
        super.onDestroy();
    }

    // PARA_TECH_PROFILE_SELECTION_V1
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

        Button importProfileButton = new Button(this);
        importProfileButton.setText("IMPORTER UN PROFIL JSON");
        importProfileButton.setOnClickListener(v -> {
            android.content.Intent intent =
                new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            startActivityForResult(intent, REQUEST_IMPORT_PROFILE);
        });
        content.addView(importProfileButton);

        // PARA_TECH_PROFILE_EDIT_V1
        final String[] editingProfile = {null};

        final Runnable[] refreshProfiles = new Runnable[1];
        refreshProfiles[0] = () -> {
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

                // PARA_TECH_PROFILE_ACTIVE_BADGE_V1
                if (name.equals(LocalProfileStore.getSelectedProfileName(this))) {
                    TextView activeBadge = label("✓ PROFIL ACTIF", 12, 0xFF21C77A);
                    activeBadge.setTypeface(null, Typeface.BOLD);
                    row.addView(activeBadge);
                }


                Button select = new Button(this);
                select.setText(
                    name.equals(LocalProfileStore.getSelectedProfileName(this))
                    ? "ACTIF" : "SÉLECTIONNER"
                );
                select.setTextSize(9);
                select.setOnClickListener(v -> {
                    boolean ok = LocalProfileStore.setSelectedProfile(this, name);
                    if (ok) {
                        if (selectedProfile != null) {
                            selectedProfile.setText("Profil : " + name);
                        }
                        Toast.makeText(this, "Profil sélectionné : " + name,
                            Toast.LENGTH_SHORT).show();
                        refreshProfiles[0].run() ;
                    }
                });
                row.addView(select);

                Button export = new Button(this);
                export.setText("EXPORTER");
                export.setTextSize(9);
                export.setOnClickListener(v -> {
                    exportProfileFile(item);
                });
                row.addView(export);

                Button delete = new Button(this);
                delete.setText("SUPPRIMER");
                delete.setTextSize(9);
                delete.setOnClickListener(v -> {
                    LocalProfileStore.deleteProfile(this, name);
                    refreshProfiles[0].run() ;
                });
                row.addView(delete);

                profileList.addView(row);
            }
        };

        Button saveProfileButton = action("ENREGISTRER LE PROFIL");
        saveProfileButton.setOnClickListener(v -> {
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
            refreshProfiles[0].run() ;
        });

        refreshProfiles[0].run() ;
    }


    // PARA_TECH_PROFILE_TRANSFER_V1
    private void exportProfileFile(org.json.JSONObject profile) {
        try {
            pendingProfileExport = new org.json.JSONObject();
            pendingProfileExport.put("format", "PARA_TECH_VPN_PROFILE");
            pendingProfileExport.put("version", 1);
            pendingProfileExport.put("profile", new org.json.JSONObject(profile.toString()));

            String name = profile.optString("name", "profil")
                .replaceAll("[^a-zA-Z0-9_-]", "_");

            android.content.Intent intent =
                new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(android.content.Intent.EXTRA_TITLE, name + ".json");
            startActivityForResult(intent, REQUEST_EXPORT_PROFILE);
        } catch (Exception e) {
            Toast.makeText(this, "Erreur de préparation du profil.",
                Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_VPN_PERMISSION) {
            if (resultCode == RESULT_OK) {
                startVpnService();
            } else {
                Toast.makeText(this, "Autorisation VPN refusée.",
                    Toast.LENGTH_LONG).show();
                refreshConnectionUI();
            }
            return;
        }


        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            pendingProfileExport = null;
            return;
        }

        try {
            if (requestCode == REQUEST_EXPORT_PROFILE) {
                if (pendingProfileExport == null) return;

                java.io.OutputStream output =
                    getContentResolver().openOutputStream(data.getData());

                if (output == null) throw new java.io.IOException("Fichier inaccessible.");

                try (java.io.OutputStreamWriter writer =
                         new java.io.OutputStreamWriter(output, "UTF-8")) {
                    writer.write(pendingProfileExport.toString(2));
                    writer.flush();
                }

                pendingProfileExport = null;
                Toast.makeText(this, "Profil exporté avec succès.",
                    Toast.LENGTH_LONG).show();

            } else if (requestCode == REQUEST_IMPORT_PROFILE) {
                StringBuilder contentText = new StringBuilder();

                try (java.io.BufferedReader reader =
                    new java.io.BufferedReader(
                        new java.io.InputStreamReader(
                            getContentResolver().openInputStream(data.getData()),
                            "UTF-8"
                        )
                    )) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        contentText.append(line);
                    }
                }

                org.json.JSONObject root =
                    new org.json.JSONObject(contentText.toString());

                org.json.JSONObject profile = root.optJSONObject("profile");
                if (profile == null) profile = root;

                String name = profile.optString("name", "").trim();
                if (name.isEmpty()) {
                    throw new Exception("Le fichier ne contient pas de nom de profil.");
                }

                boolean saved = LocalProfileStore.saveProfile(
                    this,
                    name,
                    profile.optString("host", ""),
                    profile.optString("port", ""),
                    profile.optString("username", "")
                );

                if (!saved) throw new Exception("Enregistrement impossible.");

                Toast.makeText(this, "Profil importé : " + name,
                    Toast.LENGTH_LONG).show();

                openPage("PROFILS");
            }
        } catch (Exception e) {
            Toast.makeText(this, "Erreur : " + e.getMessage(),
                Toast.LENGTH_LONG).show();
        }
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


    // PARA_TECH_NAVIGATION_V2
    private void buildNavigation() {
        navigation = new LinearLayout(this);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setGravity(Gravity.CENTER);
        navigation.setPadding(5, 5, 5, 5);
        navigation.setBackground(rounded(panel, 18));

        String[] pages = {
            "ACCUEIL", "PROFILS", "PAYLOAD", "JOURNAL", "PLUS"
        };

        String[] icons = {
            "⌂", "♙", "⇄", "▤", "⚙"
        };

        for (int i = 0; i < pages.length; i++) {
            final String item = pages[i];
            String destination =
                item.equals("PLUS") ? "PARAMÈTRES" : item;

            boolean active = currentPage.equals(destination);

            LinearLayout tabContainer = new LinearLayout(this);
            tabContainer.setOrientation(LinearLayout.VERTICAL);
            tabContainer.setGravity(Gravity.CENTER);
            tabContainer.setPadding(2, 6, 2, 6);

            if (active) {
                tabContainer.setBackground(rounded(bg, 12));
            }

            TextView icon = label(icons[i], 18, active ? blue : muted);
            icon.setGravity(Gravity.CENTER);
            tabContainer.addView(icon);

            TextView tab = label(item, 9, active ? blue : muted);
            tab.setGravity(Gravity.CENTER);
            tab.setTypeface(null, Typeface.BOLD);
            tabContainer.addView(tab);

            tabContainer.setOnClickListener(v -> openPage(destination));

            navigation.addView(tabContainer,
                new LinearLayout.LayoutParams(0, 58, 1));
        }
    }
}
