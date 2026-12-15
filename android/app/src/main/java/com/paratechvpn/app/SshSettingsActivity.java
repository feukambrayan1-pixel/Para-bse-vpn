package com.paratechvpn.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;

public class SshSettingsActivity extends Activity {

    private EditText host, port, username, password;

    @Override
    public void onCreate(Bundle savedInstanceState) {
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
        host.setText(SshPayloadPreset.SERVER);
        layout.addView(host);

        port = field("Port SSH");
        port.setText(String.valueOf(SshPayloadPreset.SSH_PORT));
        layout.addView(port);

        username = field("Nom utilisateur");
        username.setText(SshPayloadPreset.USERNAME);
        layout.addView(username);

        password = field("Mot de passe");
        password.setInputType(129);
        layout.addView(password);

        Button save = new Button(this);
        save.setText("ENREGISTRER");
        layout.addView(save);

        save.setOnClickListener(v -> {
            Toast.makeText(this,
                "Paramètres saisis. Enregistrement à intégrer.",
                Toast.LENGTH_SHORT).show();
        });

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
}
