package sn.isep.ui;

import sn.isep.modele.Utilisateur;

/** L'utilisateur connecté, partagé par toutes les fenêtres. */
public final class Session {

    private static Utilisateur utilisateur;

    private Session() {
    }

    public static Utilisateur utilisateur() {
        return utilisateur;
    }

    public static void ouvrir(Utilisateur u) {
        utilisateur = u;
    }

    public static void fermer() {
        utilisateur = null;
    }
}
