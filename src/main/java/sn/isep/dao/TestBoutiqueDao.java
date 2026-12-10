package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import sn.isep.modele.Boutique;
import sn.isep.modele.StatutBoutique;
import sn.isep.util.Connexion;

/** Essai manuel du BoutiqueDao : cree des donnees de test puis les supprime. */
public class TestBoutiqueDao {

    public static void main(String[] args) throws Exception {
        long userId;
        String sqlUser = "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) "
                + "VALUES (?, ?, ?, ?, 'VENDEUR')";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sqlUser, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "Vendeur Test");
            ps.setString(2, "test" + System.currentTimeMillis() + "@exemple.sn");
            ps.setString(3, "x");
            ps.setString(4, "x");
            ps.executeUpdate();
            try (ResultSet r = ps.getGeneratedKeys()) {
                r.next();
                userId = r.getLong(1);
            }
        }

        BoutiqueDao dao = new BoutiqueDao();
        Boutique b = dao.creer(new Boutique(userId, "Boutique test " + System.currentTimeMillis(),
                "Essai", "Wave 770000000"));
        System.out.println("Creee : " + b);

        dao.changerStatut(b.getId(), StatutBoutique.VALIDEE);
        System.out.println("Relue : " + dao.trouverParId(b.getId()).orElseThrow());
        System.out.println("Boutiques du proprietaire : " + dao.trouverParProprietaire(userId).size());

        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate("DELETE FROM boutique WHERE id = " + b.getId());
            st.executeUpdate("DELETE FROM utilisateur WHERE id = " + userId);
        }
        System.out.println("Nettoyage fait.");
    }
}