package com.paratechvpn.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class NpvFilesActivity extends Activity {

    private static final int IMPORT_FILE = 601;
    private static final int EXPORT_FILE = 602;
    private static final String PREF = "para_npv_files";
    private static final String KEY = "saved_configs";

    private LinearLayout root, list;
    private EditText name, host, port, username, payload;
    private JSONArray configs = new JSONArray();
    private JSONObject pendingExport;
    private JSONObject editingConfig;

    private final int bg = Color.rgb(7, 16, 34);
    private final int panel = Color.rgb(17, 34, 61);
    private final int blue = Color.rgb(0, 174, 255);
    private final int white = Color.WHITE;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        loadConfigs();
        buildScreen();
    }

    private GradientDrawable rounded(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(18);
        return d;
    }

    private TextView label(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(white);
        t.setPadding(8, 12, 8, 12);
        return t;
    }

    private EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(white);
        e.setHintTextColor(Color.LTGRAY);
        e.setTextSize(14);
        e.setInputType(type);
        e.setPadding(14, 8, 14, 8);
        e.setBackground(rounded(panel));
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 5, 0, 5);
        root.addView(e, lp);
        return e;
    }

    private Button button(String title) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextColor(white);
        b.setTextSize(13);
        b.setBackground(rounded(blue));
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 7, 0, 7);
        root.addView(b, lp);
        return b;
    }

    private void buildScreen() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 16, 16, 12);
        root.setBackgroundColor(bg);

        TextView title = label("GESTIONNAIRE NPV", 23);
        title.setTextColor(blue);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        root = body;

        root.addView(label("Créer une configuration", 18));

        name = field("Nom de la configuration",
            android.text.InputType.TYPE_CLASS_TEXT);
        host = field("Hôte (facultatif)",
            android.text.InputType.TYPE_CLASS_TEXT);
        port = field("Port",
            android.text.InputType.TYPE_CLASS_NUMBER);
        username = field("Nom d'utilisateur",
            android.text.InputType.TYPE_CLASS_TEXT);
        payload = field("Payload (facultatif)",
            android.text.InputType.TYPE_CLASS_TEXT |
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        payload.setSingleLine(false);
        payload.setMinLines(3);

        Button create = button("CRÉER ET EXPORTER .NPV");
        create.setOnClickListener(v -> createConfig());

        Button importButton = button("IMPORTER UN FICHIER .NPV");
        importButton.setOnClickListener(v -> importFile());

        root.addView(label("MES CONFIGURATIONS", 18));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        setContentView(body.getParent() == null ? scroll : scroll);
        refreshList();
    }

    private void loadConfigs() {
        try {
            String raw = getSharedPreferences(PREF, MODE_PRIVATE)
                .getString(KEY, "[]");
            configs = new JSONArray(raw);
        } catch (Exception e) {
            configs = new JSONArray();
        }
    }

    private void saveConfigs() {
        getSharedPreferences(PREF, MODE_PRIVATE).edit()
            .putString(KEY, configs.toString())
            .apply();
    }

    private JSONObject makeConfig() throws Exception {
        String configName = name.getText().toString().trim();
        if (configName.isEmpty()) {
            name.setError("Donne un nom à la configuration");
            return null;
        }

        String portValue = port.getText().toString().trim();
        if (!portValue.isEmpty()) {
            try {
                int portNumber = Integer.parseInt(portValue);
                if (portNumber < 1 || portNumber > 65535) {
                    port.setError("Port entre 1 et 65535");
                    return null;
                }
            } catch (NumberFormatException e) {
                port.setError("Port invalide");
                return null;
            }
        }

        JSONObject obj = new JSONObject();
        obj.put("format", "para-tech-vpn-profile");
        obj.put("version", 1);
        obj.put("name", configName);
        obj.put("host", host.getText().toString().trim());
        obj.put("port", port.getText().toString().trim());
        obj.put("username", username.getText().toString().trim());
        obj.put("payload", payload.getText().toString());
        return obj;
    }

    private void createConfig() {
        try {
            JSONObject obj = makeConfig();
            if (obj == null) return;

            if (editingConfig != null) {
                JSONArray updated = new JSONArray();
                boolean replaced = false;

                for (int i = 0; i < configs.length(); i++) {
                    JSONObject item = configs.optJSONObject(i);

                    if (item == editingConfig) {
                        updated.put(obj);
                        replaced = true;
                    } else if (item != null) {
                        updated.put(item);
                    }
                }

                if (!replaced) {
                    updated.put(obj);
                }

        
        // PARA_TECH_NPV_CLEAR_SELECTION_V1
        String selectedName = getSharedPreferences("para_npv_files", MODE_PRIVATE)
            .getString("selected_config_name", "");
        if (editingConfig.optString("name", "").equals(selectedName)
                && !editingConfig.optString("name", "").equals(obj.optString("name", ""))) {
            getSharedPreferences("para_npv_files", MODE_PRIVATE)
                .edit().remove("selected_config_name").apply();
        }

        configs = updated;
                editingConfig = null;
                message("Configuration modifiée.");
            } else {
                configs.put(obj);
                message("Nouvelle configuration enregistrée.");
            }

            saveConfigs();
            pendingExport = obj;
            refreshList();
            exportFile();
        } catch (Exception e) {
            message("Impossible de créer la configuration.");
        }
    }

    private void importFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, IMPORT_FILE);
    }

    private void exportFile() {
        if (pendingExport == null) {
            message("Sélectionne une configuration à exporter.");
            return;
        }

        String filename = pendingExport.optString("name", "config")
            .replaceAll("[^a-zA-Z0-9_-]", "_") + ".npv";

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, filename);
        startActivityForResult(intent, EXPORT_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null ||
            data.getData() == null) return;

        try {
            if (requestCode == IMPORT_FILE) {
                InputStream in = getContentResolver()
                    .openInputStream(data.getData());
                if (in == null) throw new Exception("Fichier inaccessible");

                byte[] bytes = new byte[0];
                java.io.ByteArrayOutputStream buffer =
                    new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int count;

                while ((count = in.read(chunk)) != -1) {
                    buffer.write(chunk, 0, count);
                    if (buffer.size() > 1024 * 1024) {
                        in.close();
                        throw new Exception("Fichier trop volumineux");
                    }
                }
                in.close();

                String raw = new String(
                    buffer.toByteArray(), StandardCharsets.UTF_8
                );

                JSONObject obj = new JSONObject(raw);

                if (!obj.has("name") ||
                    !"para-tech-vpn-profile".equals(
                        obj.optString("format"))) {
                    throw new Exception(
                        "Format non reconnu. Fichier PARA TECH VPN attendu."
                    );
                }

                configs.put(obj);
                saveConfigs();
                refreshList();
                message("Configuration importée.");

            } else if (requestCode == EXPORT_FILE) {
                OutputStream out = getContentResolver()
                    .openOutputStream(data.getData());

                if (out == null) throw new Exception("Export impossible");

                out.write(pendingExport.toString(2)
                    .getBytes(StandardCharsets.UTF_8));
                out.close();
                message("Fichier .npv exporté.");
            }
        } catch (Exception e) {
            message("Erreur : " + e.getMessage());
        }
    }


    // PARA_TECH_NPV_SUMMARY_V1
    private void addNpvSummary() {
        String activeName = getSharedPreferences("para_npv_files", MODE_PRIVATE)
            .getString("selected_config_name", "");

        TextView summary = label(
            "MES CONFIGURATIONS NPV\\n" +
            "Nombre enregistré : " + configs.length() + "\\n" +
            "Configuration active : " +
            (activeName.isEmpty() ? "Aucune" : activeName + ".npv"),
            15
        );

        summary.setPadding(16, 16, 16, 16);
        summary.setBackground(rounded(panel));
        list.addView(summary, 0);
    }

    private void refreshList() {
        if (list == null) return;
        list.removeAllViews();
        addNpvSummary();

        for (int i = 0; i < configs.length(); i++) {
            JSONObject obj = configs.optJSONObject(i);
            if (obj == null) continue;

            final JSONObject selected = obj;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(12, 8, 12, 8);
            row.setBackground(rounded(panel));

            TextView info = label(
                selected.optString("name") + ".npv", 15
            );
            row.addView(info);
            // PARA_TECH_NPV_VIEW_V1
            Button view = new Button(this);
            view.setText("CONSULTER");
            view.setOnClickListener(v -> {
                String details =
                    "Nom : " + selected.optString("name") +
                    "\\nHôte : " + selected.optString("host") +
                    "\\nPort : " + selected.optString("port") +
                    "\\nUtilisateur : " + selected.optString("username") +
                    "\\n\\nPayload :\\n" + selected.optString("payload");

                new android.app.AlertDialog.Builder(this)
                    .setTitle("Configuration .NPV")
                    .setMessage(details)
                    .setPositiveButton("FERMER", null)
                    .setNeutralButton("MODIFIER", (dialog, which) ->
                        loadIntoForm(selected))
                    .show();
            });
            row.addView(view);

            // PARA_TECH_NPV_SELECT_V1
            Button selectConfig = new Button(this);
            selectConfig.setText("SÉLECTIONNER");
            selectConfig.setOnClickListener(v -> {
                String configName = selected.optString("name", "");
                getSharedPreferences("para_npv_files", MODE_PRIVATE)
                    .edit().putString("selected_config_name", configName).apply();
                message("Configuration NPV sélectionnée : " + configName);
                refreshList();
            });
            row.addView(selectConfig);



            Button edit = new Button(this);
            edit.setText("MODIFIER");
            edit.setOnClickListener(v -> loadIntoForm(selected));
            row.addView(edit);

            Button export = new Button(this);
            export.setText("EXPORTER");
            export.setOnClickListener(v -> {
                pendingExport = selected;
                exportFile();
            });
            row.addView(export);

            Button delete = new Button(this);
            delete.setText("SUPPRIMER");
            delete.setOnClickListener(v -> {
                removeConfig(selected);
            });
            row.addView(delete);

            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, 6, 0, 6);
            list.addView(row, lp);
        }
    }


    private void loadIntoForm(JSONObject obj) {
        editingConfig = obj;

        name.setText(obj.optString("name", ""));
        host.setText(obj.optString("host", ""));
        port.setText(obj.optString("port", ""));
        username.setText(obj.optString("username", ""));
        payload.setText(obj.optString("payload", ""));

        message("Configuration chargée. Modifie les champs puis enregistre.");
        name.requestFocus();
    }

    private void removeConfig(JSONObject selected) {
        JSONArray updated = new JSONArray();

        for (int i = 0; i < configs.length(); i++) {
            JSONObject item = configs.optJSONObject(i);
            if (item != selected) updated.put(item);
        }

        configs = updated;
        saveConfigs();
        refreshList();
        message("Configuration supprimée.");
    }

    private void message(String value) {
        Toast.makeText(this, value, Toast.LENGTH_LONG).show();
    }
}
