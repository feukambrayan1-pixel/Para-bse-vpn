package com.paratechvpn.app;

import android.content.Context;
import android.os.ParcelFileDescriptor;
import java.io.File;

public final class HevTunnelPreflight {

    private HevTunnelPreflight() {}

    public static String check(
            Context context,
            ParcelFileDescriptor tun,
            int socksPort) {

        if (context == null)
            return "ERREUR: contexte Android absent";

        if (tun == null || !tun.getFileDescriptor().valid())
            return "ERREUR: interface TUN invalide";

        if (socksPort < 1024 || socksPort > 65535)
            return "ERREUR: port SOCKS5 invalide";

        File config = new File(
            context.getFilesDir(), "para-hev-tunnel.yml");

        if (!config.isFile() || !config.canRead())
            return "ERREUR: configuration Hev absente";

        File library = new File(
            context.getApplicationInfo().nativeLibraryDir,
            "libhev-socks5-tunnel.so");

        if (!library.isFile())
            return "ERREUR: bibliothèque native Hev absente";

        try {
            Class.forName("hev.htproxy.TProxyService");
        } catch (Exception | LinkageError e) {
            return "ERREUR: moteur natif Hev indisponible";
        }

        return "PRET: éléments détectés";
    }
}
