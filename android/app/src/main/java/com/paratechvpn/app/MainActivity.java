package com.paratechvpn.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;

public class MainActivity extends Activity {

    private static final int VPN_PERMISSION_REQUEST = 1001;

    private final int bg = Color.rgb(8, 20, 38);
    private final int cyan = Color.rgb(49, 201, 237);

    private TextView status;

    private TextView makeText(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private Button makeButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        return b;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(24, 35, 24, 35);
        layout.setBackgroundColor(bg);

        TextView title = makeText("PARA TECH VPN", 30);
        title.setTextColor(cyan);
        layout.addView(title);

        layout.addView(makeText("Bienvenue", 20));

        status = makeText("Statut : Déconnecté", 17);
        status.setTextColor(cyan);
        layout.addView(status);

        Button connect = makeButton("CONNECTER");
        layout.addView(connect);

        Button settings = makeButton("PARAMÈTRES SSH");
        layout.addView(settings);

        connect.setOnClickListener(v -> {
            android.content.Intent intent =
                android.net.VpnService.prepare(this);

            if (intent != null) {
                startActivityForResult(intent, VPN_PERMISSION_REQUEST);
            } else {
                status.setText("Autorisation VPN accordée");
            }
        });

        settings.setOnClickListener(v -> {
            android.content.Intent intent =
                new android.content.Intent(this, SshSettingsActivity.class);
            startActivity(intent);
        });

        setContentView(layout);
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode,
        android.content.Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == VPN_PERMISSION_REQUEST) {
            status.setText(resultCode == RESULT_OK
                ? "Autorisation VPN accordée"
                : "Autorisation VPN refusée");
        }
    }
}
