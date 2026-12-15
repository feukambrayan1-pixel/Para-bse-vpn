package com.paratechvpn.app;

import android.app.Activity;
import android.net.VpnService;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.InputType;

public class MainActivity extends Activity {

    private LinearLayout root, content;
    private TextView status;
    private static final int VPN_REQUEST = 1001;

    private final int bg = Color.rgb(9, 18, 35);
    private final int panel = Color.rgb(20, 35, 57);
    private final int blue = Color.rgb(0, 174, 239);

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        showHome();
    }

    private void base(String title) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 20, 18, 12);
        root.setBackgroundColor(bg);

        TextView heading = new TextView(this);
        heading.setText("PARA TECH VPN");
        heading.setTextColor(blue);
        heading.setTextSize(25);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(5, 10, 5, 15);
        root.addView(heading);

        TextView section = new TextView(this);
        section.setText(title);
        section.setTextColor(Color.WHITE);
        section.setTextSize(19);
        section.setPadding(5, 8, 5, 14);
        root.addView(section);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
            -1, 0, 1
        ));

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"Accueil", "SSH", "Payload", "Journal", "Réglages"};
        Runnable[] actions = {
            () -> showHome(),
            () -> showSSH(),
            () -> showPayload(),
            () -> showLogs(),
            () -> showSettings()
        };

        for (int i = 0; i < names.length; i++) {
            final int index = i;
            Button button = new Button(this);
            button.setText(names[i]);
            button.setTextSize(9);
            button.setPadding(1, 5, 1, 5);
            button.setOnClickListener(v -> actions[index].run());
            nav.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
        }

        root.addView(nav);
        setContentView(root);
    }

    private void addText(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setPadding(12, 12, 12, 12);
        content.addView(t);
    }

    private EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(Color.LTGRAY);
        e.setInputType(type);
        e.setSingleLine(true);
        e.setPadding(12, 8, 12, 8);
        content.addView(e);
        return e;
    }

    private Button action(String label, Runnable task) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> task.run());
        content.addView(b);
        return b;
    }

    private void showHome() {
        base("ACCUEIL");
        addText("Bienvenue dans PARA TECH VPN", 20);

        status = new TextView(this);
        status.setText("STATUT : DÉCONNECTÉ");
        status.setTextColor(Color.YELLOW);
        status.setTextSize(18);
        status.setGravity(Gravity.CENTER);
        status.setPadding(15, 25, 15, 25);
        content.addView(status);

        action("CONNECTER", this::requestConnection);
        action("DÉCONNECTER", () -> {
            status.setText("STATUT : DÉCONNECTÉ");
            Toast.makeText(this,
                "Aucune session SSH active à fermer.",
                Toast.LENGTH_SHORT).show();
        });

        addText("Configure ton serveur dans l'onglet SSH.", 14);
    }

    private void requestConnection() {
        Intent intent = VpnService.prepare(this);
        if (intent != null) {
            startActivityForResult(intent, VPN_REQUEST);
        } else {
            Toast.makeText(this,
                "Autorisation VPN déjà accordée. Le tunnel SSH doit encore être établi.",
                Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST) {
            if (resultCode == RESULT_OK) {
                Toast.makeText(this,
                    "Autorisation accordée. Tunnel SSH non encore démarré.",
                    Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this,
                    "Autorisation VPN refusée.",
                    Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showSSH() {
        base("CONFIGURATION SSH");

        EditText profile = field("Nom du profil", InputType.TYPE_CLASS_TEXT);
        EditText host = field("Adresse du serveur", InputType.TYPE_CLASS_TEXT);
        EditText port = field("Port SSH", InputType.TYPE_CLASS_NUMBER);
        EditText username = field("Nom utilisateur", InputType.TYPE_CLASS_TEXT);
        EditText password = field("Mot de passe",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        try {
            String[] saved = SshProfileStore.load(this);
            host.setText(saved[0]);
            port.setText(saved[1]);
            username.setText(saved[2]);
            password.setText(saved[3]);
            profile.setText("Mon profil SSH");
        } catch (Exception e) {
            Toast.makeText(this, "Impossible de charger le profil.",
                Toast.LENGTH_LONG).show();
        }

        action("ENREGISTRER LE PROFIL", () -> {
            String h = host.getText().toString().trim();
            String p = port.getText().toString().trim();
            String u = username.getText().toString().trim();
            String pw = password.getText().toString();

            if (h.isEmpty() || u.isEmpty() || pw.isEmpty()) {
                Toast.makeText(this, "Remplis le serveur, utilisateur et mot de passe.",
                    Toast.LENGTH_LONG).show();
                return;
            }

            try {
                int number = Integer.parseInt(p);
                if (number < 1 || number > 65535) {
                    throw new NumberFormatException();
                }

                SshProfileStore.save(this, h, p, u, pw);
                Toast.makeText(this, "Profil SSH enregistré de façon chiffrée.",
                    Toast.LENGTH_LONG).show();
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Port invalide.",
                    Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Erreur de sauvegarde sécurisée.",
                    Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showPayload() {
        base("CONFIGURATION PAYLOAD");
        addText("Payload HTTP CONNECT", 16);
        EditText payload = field("CONNECT [host]:[port] HTTP/1.1",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        payload.setSingleLine(false);
        payload.setMinLines(4);
        action("ENREGISTRER PAYLOAD", () ->
            Toast.makeText(this,
                "Payload affiché. Sauvegarde à raccorder.",
                Toast.LENGTH_SHORT).show()
        );
    }

    private void showLogs() {
        base("JOURNAL");
        addText("PARA TECH VPN démarré.", 14);
        addText("Aucune session SSH active.", 14);
        addText("Le transport VPN reste à intégrer.", 14);
    }

    private void showSettings() {
        base("PARAMÈTRES");
        addText("PARA TECH VPN — Version 1.0.0", 16);
        addText("Configuration et sécurité", 16);
        addText("Les mots de passe devront être conservés dans le stockage sécurisé Android.", 14);
    }
}
