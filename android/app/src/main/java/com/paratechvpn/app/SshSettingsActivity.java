package com.paratechvpn.app;

import android.app.Activity;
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

        Button save = new Button(this);
        save.setText("ENREGISTRER");
        layout.addView(save);

        save.setOnClickListener(v -> saveSettings());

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

    private void saveSettings() {
        try {
            String server = host.getText().toString().trim();
            String portText = port.getText().toString().trim();
            String user = username.getText().toString().trim();
            String pass = password.getText().toString();

            int portNumber = Integer.parseInt(portText);

            SshConfigStore.save(
                this,
                server,
                portNumber,
                user,
                pass
            );

            password.setText("");

            Toast.makeText(
                this,
                "Paramètres SSH enregistrés et mot de passe protégé.",
                Toast.LENGTH_LONG
            ).show();

        } catch (NumberFormatException e) {
            Toast.makeText(
                this,
                "Le port SSH doit être un nombre.",
                Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {
            Toast.makeText(
                this,
                "Erreur : " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }
}
