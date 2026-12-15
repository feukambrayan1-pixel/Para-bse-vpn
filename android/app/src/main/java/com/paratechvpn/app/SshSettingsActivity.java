package com.paratechvpn.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.text.InputType;
import android.widget.*;

public class SshSettingsActivity extends Activity {

    private EditText host;
    private EditText port;
    private EditText username;
    private EditText password;
    private EditText fingerprint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 30, 24, 24);
        layout.setBackgroundColor(Color.rgb(8, 20, 38));

        TextView title = new TextView(this);
        title.setText("PARAMÈTRES SSH");
        title.setTextColor(Color.rgb(49, 201, 237));
        title.setTextSize(25);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        host = field("Serveur SSH");
        host.setText(SshConfigStore.getHost(this));
        layout.addView(host);

        port = field("Port SSH");
        port.setInputType(InputType.TYPE_CLASS_NUMBER);
        port.setText(String.valueOf(SshConfigStore.getPort(this)));
        layout.addView(port);

        username = field("Nom utilisateur");
        username.setText(SshConfigStore.getUsername(this));
        layout.addView(username);

        password = field("Mot de passe SSH");
        password.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        password.setHint("Laisser vide pour conserver le mot de passe");
        layout.addView(password);

        TextView fingerprintTitle = new TextView(this);
        fingerprintTitle.setText("EMPREINTE DU SERVEUR");
        fingerprintTitle.setTextColor(Color.rgb(49, 201, 237));
        fingerprintTitle.setTextSize(16);
        layout.addView(fingerprintTitle);

        fingerprint = field("SHA256:...");
        fingerprint.setInputType(InputType.TYPE_CLASS_TEXT);
        fingerprint.setHint(
            "Empreinte SHA-256 fournie par ton hébergeur"
        );

        String saved = SshHostKeyStore.getFingerprint(
            this,
            SshConfigStore.getHost(this),
            SshConfigStore.getPort(this)
        );

        if (saved != null) {
            fingerprint.setText(saved);
        }

        layout.addView(fingerprint);

        TextView warning = new TextView(this);
        warning.setText(
            "Attention : n'enregistre que l'empreinte confirmée " +
            "par ton fournisseur SSH. Une empreinte inconnue " +
            "ne doit pas être approuvée."
        );
        warning.setTextColor(Color.YELLOW);
        warning.setTextSize(13);
        layout.addView(warning);

        Button save = new Button(this);
        save.setText("ENREGISTRER LES PARAMÈTRES");
        layout.addView(save);
        save.setOnClickListener(v -> saveSettings());

        Button saveFingerprint = new Button(this);
        saveFingerprint.setText("APPROUVER L'EMPREINTE SHA-256");
        layout.addView(saveFingerprint);
        saveFingerprint.setOnClickListener(v -> saveFingerprint());


        // PARA_TECH_SSH_TEST_BUTTON_V1
        Button testConnection = new Button(this);
        testConnection.setText("TESTER LA CONNEXION SSH");
        layout.addView(testConnection);
        testConnection.setOnClickListener(v -> openSshTest());

        setContentView(layout);
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(Color.LTGRAY);
        return e;
    }


    private void openSshTest() {
        try {
            String server = host.getText().toString().trim();
            int portNumber = Integer.parseInt(
                port.getText().toString().trim()
            );
            String user = username.getText().toString().trim();

            if (server.isEmpty() || user.isEmpty()
                    || portNumber < 1 || portNumber > 65535) {
                showError("Vérifie le serveur, le port et le nom utilisateur.");
                return;
            }

            SshConfigStore.save(
                this,
                server,
                portNumber,
                user,
                password.getText().toString()
            );

            password.setText("");

            startActivity(new Intent(
                SshSettingsActivity.this,
                SshTestActivity.class
            ));

        } catch (NumberFormatException e) {
            showError("Le port SSH doit être un nombre valide.");
        } catch (Exception e) {
            showError("Impossible d'enregistrer : " + e.getMessage());
        }
    }

    private void saveSettings() {
        try {
            String server = host.getText().toString().trim();
            int portNumber = Integer.parseInt(
                port.getText().toString().trim()
            );

            SshConfigStore.save(
                this,
                server,
                portNumber,
                username.getText().toString().trim(),
                password.getText().toString()
            );

            password.setText("");

            Toast.makeText(
                this,
                "Paramètres SSH enregistrés.",
                Toast.LENGTH_LONG
            ).show();

        } catch (NumberFormatException e) {
            showError("Le port SSH doit être un nombre.");
        } catch (Exception e) {
            showError("Erreur : " + e.getMessage());
        }
    }

    private void saveFingerprint() {
        try {
            String server = host.getText().toString().trim();
            int portNumber = Integer.parseInt(
                port.getText().toString().trim()
            );
            String value = fingerprint.getText().toString().trim();

            if (value.isEmpty()) {
                showError("Saisis une empreinte SHA-256.");
                return;
            }

            new android.app.AlertDialog.Builder(this)
                .setTitle("Confirmer l'empreinte")
                .setMessage(
                    "As-tu vérifié cette empreinte auprès de " +
                    "ton fournisseur SSH par un canal fiable ?\n\n" +
                    value
                )
                .setNegativeButton("ANNULER", null)
                .setPositiveButton("OUI, J'AI VÉRIFIÉ", (dialog, which) -> {
                    try {
                        SshHostKeyStore.trustFingerprint(
                            this, server, portNumber, value
                        );

                        Toast.makeText(
                            this,
                            "Empreinte enregistrée.",
                            Toast.LENGTH_LONG
                        ).show();

                    } catch (Exception e) {
                        showError("Erreur : " + e.getMessage());
                    }
                })
                .show();

        } catch (NumberFormatException e) {
            showError("Vérifie le port SSH.");
        }
    }

    private void showError(String message) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show();
    }
}
