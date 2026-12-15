package com.paratechvpn.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;

public class MainActivity extends Activity {
    // PARA_TECH_VPN_PERMISSION_V1
    private static final int VPN_PERMISSION_REQUEST = 1001;

    private void requestVpnPermission() {
        android.content.Intent intent =
            android.net.VpnService.prepare(this);

        if (intent != null) {
            startActivityForResult(intent, VPN_PERMISSION_REQUEST);
        } else {
            android.widget.Toast.makeText(
                this,
                "Autorisation VPN déjà accordée",
                android.widget.Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode,
        android.content.Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == VPN_PERMISSION_REQUEST) {
            String message = resultCode == RESULT_OK
                ? "Autorisation VPN accordée"
                : "Autorisation VPN refusée";

            android.widget.Toast.makeText(
                this, message, android.widget.Toast.LENGTH_LONG
            ).show();
        }
    }


    int bg = Color.rgb(8, 20, 38);
    int cyan = Color.rgb(49, 201, 237);

    EditText host, port, username, password;

    TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(Color.BLACK);
        e.setHintTextColor(Color.GRAY);
        e.setSingleLine(true);
        e.setInputType(type);
        e.setPadding(18, 12, 18, 12);
        e.setBackgroundColor(Color.WHITE);
        return e;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 35, 24, 24);
        layout.setBackgroundColor(bg);
        scroll.addView(layout);

        TextView title = text("PARA TECH VPN", 30);
        title.setTextColor(cyan);
        layout.addView(title);

        layout.addView(text("CONNEXION SSH", 18));

        host = field("Adresse du serveur SSH", 33);
        port = field("Port SSH (22)", 2);
        port.setText("22");
        username = field("Nom d'utilisateur SSH", 33);
        password = field("Mot de passe SSH", 129);

        add(layout, host);
        add(layout, port);
        add(layout, username);
        add(layout, password);

        Button connect = new Button(this);
        connect.setText("CONNECTER");
        layout.addView(connect);

        TextView status = text("Statut : Déconnecté", 16);
        status.setTextColor(cyan);
        layout.addView(status);

        connect.setOnClickListener(v -> {
            if (host.getText().toString().trim().isEmpty()
                || username.getText().toString().trim().isEmpty()
                || password.getText().toString().isEmpty()) {
                status.setText("Veuillez remplir tous les champs.");
            } else {
                status.setText("Paramètres prêts. Moteur de tunnel SSH à intégrer.");
            }
        });

        setContentView(scroll);
    }

    void add(LinearLayout layout, EditText e) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
        p.setMargins(0, 12, 0, 4);
        layout.addView(e, p);
    }
}
