package com.paratechvpn.app;

import android.net.VpnService;
import android.content.Intent;
import android.os.ParcelFileDescriptor;

public class ParaTechVpnService extends VpnService {

    // PARA_TECH_TUNNEL_COMPONENTS_V1
    private ParaTechSshClient sshClient;
    private ParaTechSocks5Server socks5Server;
    private static final int SOCKS_LOCAL_PORT = 10808;
    // PARA_TECH_BACKGROUND_START_V1
    private volatile boolean stopping = false;
    private volatile boolean startupRunning = false;
    private volatile String startupError = "";



    // PARA_TECH_VPN_SERVICE_CLASS_V1
    private ParcelFileDescriptor vpnInterface;


    // PARA_TECH_FOREGROUND_V1
    private static final String CHANNEL_ID = "paratech_vpn_channel";
    private static final int NOTIFICATION_ID = 1001;

    private void showVpnNotification(String status) {
        android.app.NotificationManager manager =
            getSystemService(android.app.NotificationManager.class);

        if (android.os.Build.VERSION.SDK_INT >= 26) {
            android.app.NotificationChannel channel =
                new android.app.NotificationChannel(
                    CHANNEL_ID,
                    "PARA TECH VPN",
                    android.app.NotificationManager.IMPORTANCE_LOW
                );
            manager.createNotificationChannel(channel);
        }

        android.app.Notification.Builder builder;

        if (android.os.Build.VERSION.SDK_INT >= 26) {
            builder = new android.app.Notification.Builder(this, CHANNEL_ID);
        } else {
            builder = new android.app.Notification.Builder(this);
        }

        android.app.Notification notification = builder
            .setContentTitle("PARA TECH VPN")
            .setContentText(status)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setOngoing(true)
            .build();

        startForeground(NOTIFICATION_ID, notification);
    }


    // PARA_TECH_SSH_START_V1
    private boolean startSshConnection() {
        sshClient = new ParaTechSshClient();

        if (!sshClient.connectSaved(this, this)) {
            startupError = sshClient.getLastError();
            if (startupError == null || startupError.trim().isEmpty()) {
                startupError = "Erreur SSH inconnue.";
            }
            android.util.Log.e("PARA_VPN", "Échec SSH : " + startupError);
            showVpnNotification(startupError);
            sshClient.disconnect();
            sshClient = null;
            return false;
        }

        startupError = "";

        showVpnNotification("Connexion SSH sécurisée établie.");
        return true;
    }

    // PARA_TECH_TUNNEL_STARTUP_V1
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (startupRunning) return START_NOT_STICKY;

        stopping = false;
        startupRunning = true;
        VpnStatus.setConnected(this, false);
        VpnStatus.setError(this, "");
        showVpnNotification("Démarrage du tunnel SSH...");

        new Thread(() -> {
            try {
                // Créer d'abord l'interface VPN Android.
                Builder builder = new Builder();
                builder.setSession("PARA TECH VPN");
                builder.addAddress("10.10.0.2", 32);
                builder.addRoute("10.10.0.0", 24);
                builder.setMtu(1500);

                vpnInterface = builder.establish();
                if (vpnInterface == null) {
                    throw new IllegalStateException(
                        "Android n'a pas créé l'interface VPN."
                    );
                }

                if (stopping) return;

                // Établir ensuite SSH avec le socket protégé.
                if (!startSshConnection()) {
                    throw new IllegalStateException(
                        startupError.isEmpty()
                            ? "Connexion SSH impossible."
                            : startupError
                    );
                }

                if (stopping) return;

                socks5Server = new ParaTechSocks5Server();
                socks5Server.start(SOCKS_LOCAL_PORT, sshClient);

                showVpnNotification("Démarrage du moteur Hev...");
                if (!HevTunnelManager.start(
                    this, vpnInterface, SOCKS_LOCAL_PORT
                )) {
                    throw new IllegalStateException(
                        "Le moteur Hev n'a pas démarré."
                    );
                }

                if (stopping) {
                    stopVpn();
                    return;
                }

                VpnStatus.setConnected(this, true);
                showVpnNotification(
                    "Tunnel technique démarré - routage Internet non activé"
                );

            } catch (Exception e) {
                android.util.Log.e("PARA_VPN", "Échec démarrage VPN", e);
                stopVpn();
                VpnStatus.setConnected(this, false);
                String message = e.getMessage();
                VpnStatus.setError(this, message == null ? "Échec du démarrage VPN" : message);
                showVpnNotification(
                    message == null ? "Échec du démarrage VPN" : message
                );
                stopSelf(startId);
            } finally {
                startupRunning = false;
            }
        }, "para-vpn-start").start();

        return START_NOT_STICKY;
    }

    public static void stopFromActivity(android.content.Context context) {
        android.content.Intent intent =
            new android.content.Intent(context, ParaTechVpnService.class);
        context.stopService(intent);
    }

    private void stopVpn() {
        HevTunnelManager.stop();

        if (socks5Server != null) {
            socks5Server.stop();
            socks5Server = null;
        }

        if (sshClient != null) {
            sshClient.disconnect();
            sshClient = null;
        }

        try {
            if (vpnInterface != null) {
                vpnInterface.close();
                vpnInterface = null;
            }
        } catch (Exception ignored) {
            vpnInterface = null;
        }
    }

    // PARA_TECH_NOTIFICATION_STOP_V1
    private void stopVpnNotification() {
        android.app.NotificationManager manager =
            (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(NOTIFICATION_ID);
        }
        stopForeground(true);
    }

    @Override
    public void onDestroy() {
        stopping = true;
        VpnStatus.setConnected(this, false);
        stopVpn();
        stopVpnNotification();
        super.onDestroy();
    }
}
