package com.paratechvpn.app;

public class VpnConnectionMessages {

    public static String getMessage(VpnConnectionState state) {
        switch (state) {
            case CONNECTING:
                return "Connexion en cours...";
            case CONNECTED:
                return "VPN connecté";
            case ERROR:
                return "Erreur de connexion";
            case DISCONNECTED:
            default:
                return "Déconnecté";
        }
    }
}
