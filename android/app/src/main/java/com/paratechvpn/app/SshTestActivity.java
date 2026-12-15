package com.paratechvpn.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SshTestActivity extends Activity {

    private TextView status;
    private Button testButton;
    private final ExecutorService executor =
        Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 30, 24, 24);
        layout.setBackgroundColor(Color.rgb(8, 20, 38));

        TextView title = new TextView(this);
        title.setText("TEST DE CONNEXION SSH");
        title.setTextColor(Color.rgb(49, 201, 237));
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        status = new TextView(this);
        status.setText("Prêt pour le test.");
        status.setTextColor(Color.WHITE);
        status.setTextSize(16);
        status.setPadding(0, 30, 0, 30);
        layout.addView(status);

        testButton = new Button(this);
        testButton.setText("TESTER LA CONNEXION");
        layout.addView(testButton);
        testButton.setOnClickListener(v -> testConnection());

        setContentView(layout);
    }

    private void testConnection() {
        testButton.setEnabled(false);
        status.setText("Connexion SSH en cours...");

        executor.execute(() -> {
            ParaTechSshClient client = new ParaTechSshClient();
            boolean connected = client.connectSaved(this);
            client.disconnect();

            runOnUiThread(() -> {
                testButton.setEnabled(true);

                if (connected) {
                    status.setText(
                        "Connexion SSH établie et empreinte vérifiée."
                    );
                } else {
                    status.setText(
                        "Connexion refusée ou impossible. Vérifie " +
                        "le réseau, le mot de passe et l'empreinte."
                    );
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
