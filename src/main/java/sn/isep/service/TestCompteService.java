package sn.isep.service;

import java.sql.Connection;
import java.sql.Statement;

import sn.isep.dao.UtilisateurDao;
import sn.isep.modele.Utilisateur;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Essai manuel du CompteService : inscription, doublon, connexion, mauvais mot de passe. */
public class TestCompteService {

    public static void main(String[] args) throws Exception {
        long t = System.currentTimeMillis();
        String email = "Fatou" + t + "@Exemple.sn";
        String motDePasse = "MotDePasse123";
        CompteService service = new CompteService();

        Utilisateur u = service.inscrire("Fatou Test", email, motDePasse, "770000000");
        System.out.println("Inscrit : " + u);

        Utilisateur relu = new UtilisateurDao().trouverParId(u.getId()).orElseThrow();
        System.out.println("Mot de passe en clair en base ? " + relu.getMotDePasseHache().contains(motDePasse));
        System.out.println("Longueur de l'empreinte : " + relu.getMotDePasseHache().length() + " caracteres");

        try {
            service.inscrire("Autre", email, motDePasse, null);
            System.out.println("ERREUR : l'e-mail en double aurait du etre refuse");
        } catch (RegleMetierException e) {
            System.out.println("E-mail en double refuse : " + e.getMessage());
        }

        try {
            service.inscrire("Court", "court" + t + "@exemple.sn", "abc", null);
            System.out.println("ERREUR : le mot de passe court aurait du etre refuse");
        } catch (RegleMetierException e) {
            System.out.println("Mot de passe court refuse : " + e.getMessage());
        }

        System.out.println("Connexion correcte : " + service.connecter(email, motDePasse).getNom());

        try {
            service.connecter(email, "MauvaisMotDePasse");
            System.out.println("ERREUR : la connexion aurait du etre refusee");
        } catch (RegleMetierException e) {
            System.out.println("Mauvais mot de passe refuse : " + e.getMessage());
        }

        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate("DELETE FROM utilisateur WHERE id = " + u.getId());
        }
        System.out.println("Nettoyage fait.");
    }
}