package com.paratechvpn.app;

import android.net.VpnService;
import android.content.Intent;
import android.os.ParcelFileDescriptor;

public class ParaTechVpnService extends VpnService {

    // PARA_TECH_TUNNEL_COMPONENTS_V1
    private ParaTechSshClient sshClient;
    private ParaTechSocks5Server socks5Server;
    private static final int SOCKS_LOCAL_PORT = 10808;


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

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // PARA_TECH_STATUS_INTEGRATION_V1
        VpnStatus.setConnected(this, false);
        showVpnNotification("Initialisation du service VPN...");
        try {
            if (vpnInterface == null) {
                Builder builder = new Builder();
                builder.setSession("PARA TECH VPN");
                builder.addAddress("10.10.0.2", 32);
                builder.addRoute("10.10.0.0", 24);
                builder.setMtu(1500);

                vpnInterface = builder.establish();

                if (vpnInterface == null) {
                    stopSelf();
                    return START_NOT_STICKY;
                }

                // PARA_TECH_INTERFACE_STATUS_V2
                VpnStatus.setConnected(this, true);
                showVpnNotification("Interface VPN créée - tunnel SSH non configuré");
            }
            return START_STICKY;
        } catch (Exception e) {
            stopVpn();
            stopSelf();
            return START_NOT_STICKY;
        }
    }

    // PARA_TECH_STOP_ACTION_V1
    public static void stopFromActivity(android.content.Context context) {
        android.content.Intent intent =
            new android.content.Intent(context, ParaTechVpnService.class);
        context.stopService(intent);
    }

    private void stopVpn() {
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
        VpnStatus.setConnected(this, false);
        stopVpn();
        stopVpnNotification();
        super.onDestroy();
    }
}
