package com.paratechvpn.app;

import android.content.Context;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.IOException;

import hev.htproxy.TProxyService;

public final class HevTunnelManager {

    private static volatile boolean started = false;

    private HevTunnelManager() {
    }

    // PARA_TECH_HEV_MANAGER_V1
    public static synchronized boolean start(
            Context context,
            ParcelFileDescriptor tun,
            int socksPort) {

        if (started) {
            if (TProxyService.TProxyIsRunning()) {
                return true;
            }
            // Réinitialiser un état devenu obsolète.
            started = false;
        }

        if (context == null || tun == null
                || !tun.getFileDescriptor().valid()) {
            return false;
        }

        if (socksPort < 1024 || socksPort > 65535) {
            return false;
        }

        File config;

        try {
            config = HevTunnelConfig.create(context, socksPort);
        } catch (IOException e) {
            return false;
        }

        boolean result;

        try {
            result = TProxyService.TProxyStartService(
                config.getAbsolutePath(),
                tun.getFd()
            );
        } catch (UnsatisfiedLinkError | RuntimeException e) {
            return false;
        }

        started = result;
        return result;
    }

    public static synchronized boolean stop() {
        try {
            boolean result = TProxyService.TProxyStopService();
            started = false;
            return result;
        } catch (UnsatisfiedLinkError | RuntimeException e) {
            started = false;
            return false;
        }
    }

    public static boolean isRunning() {
        try {
            return TProxyService.TProxyIsRunning();
        } catch (UnsatisfiedLinkError | RuntimeException e) {
            return false;
        }
    }

    public static long[] getStats() {
        try {
            return TProxyService.TProxyGetStats();
        } catch (UnsatisfiedLinkError | RuntimeException e) {
            return new long[0];
        }
    }
}
