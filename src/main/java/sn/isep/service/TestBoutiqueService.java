package sn.isep.service;

import java.sql.Connection;
import java.sql.Statement;

import sn.isep.dao.UtilisateurDao;
import sn.isep.modele.Boutique;
import sn.isep.modele.Utilisateur;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Essai manuel du BoutiqueService : ouverture, doublon, validation, suspension. */
public class TestBoutiqueService {

    public static void main(String[] args) throws Exception {
        long t = System.currentTimeMillis();
        UtilisateurDao userDao = new UtilisateurDao();
        Utilisateur u = userDao.creer(new Utilisateur("Awa Test", "awa" + t + "@exemple.sn", "x", "x", "770000000"));
        System.out.println("Compte : " + u);

        BoutiqueService service = new BoutiqueService();
        Boutique b = service.ouvrir(u.getId(), "Chez Awa " + t, "Essai", "Wave 770000000");
        System.out.println("Ouverte : " + b);

        try {
            service.ouvrir(u.getId(), "Chez Awa " + t, "Autre", "Wave 770000000");
            System.out.println("ERREUR : le doublon aurait du etre refuse");
        } catch (RegleMetierException e) {
            System.out.println("Nom en double refuse : " + e.getMessage());
        }

        service.valider(b.getId());
        System.out.println("Apres validation : role du proprietaire = "
                + userDao.trouverParId(u.getId()).orElseThrow().getRole());

        try {
            service.valider(b.getId());
            System.out.println("ERREUR : la seconde validation aurait du etre refusee");
        } catch (RegleMetierException e) {
            System.out.println("Seconde validation refusee : " + e.getMessage());
        }

        System.out.println("Apres suspension : " + service.suspendre(b.getId()));

        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate("DELETE FROM boutique WHERE id = " + b.getId());
            st.executeUpdate("DELETE FROM utilisateur WHERE id = " + u.getId());
        }
        System.out.println("Nettoyage fait.");
    }
}