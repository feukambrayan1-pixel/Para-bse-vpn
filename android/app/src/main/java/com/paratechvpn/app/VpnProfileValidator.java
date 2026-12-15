package com.paratechvpn.app;

public class VpnProfileValidator {

    public static String validate(VpnProfile profile) {
        if (profile == null) {
            return "Profil manquant.";
        }

        if (profile.getServer() == null ||
            profile.getServer().trim().isEmpty()) {
            return "Adresse du serveur obligatoire.";
        }

        if (profile.getPort() < 1 || profile.getPort() > 65535) {
            return "Port invalide.";
        }

        if (profile.getUsername() == null ||
            profile.getUsername().trim().isEmpty()) {
            return "Nom d'utilisateur obligatoire.";
        }

        return null;
    }
}
