package sn.isep.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import sn.isep.modele.Boutique;
import sn.isep.modele.Categorie;
import sn.isep.modele.EtatOffre;
import sn.isep.modele.Offre;
import sn.isep.modele.Produit;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Essai manuel : doublon (RG-02), stock disponible (RG-03), verrou optimiste (RG-07). */
public class TestOffreDao {

    public static void main(String[] args) throws Exception {
        long t = System.currentTimeMillis();
        long userId = creerUtilisateur(t);
        Boutique b = new BoutiqueDao().creer(new Boutique(userId, "Boutique offre " + t, "Essai", "Wave 77"));
        Categorie cat = new CategorieDao().creer(new Categorie(null, "Cat " + t, null));
        Produit p = new ProduitDao().creer(new Produit(cat.getId(), "Produit " + t, "Essai", "MarqueTest"));

        OffreDao dao = new OffreDao();
        Offre o = dao.creer(new Offre(b.getId(), p.getId(), new BigDecimal("150000.00"), 10, 2, EtatOffre.NEUF));
        System.out.println("Creee  : " + o);
        System.out.println("Stock disponible : " + o.getStockDisponible());

        try {
            dao.creer(new Offre(b.getId(), p.getId(), new BigDecimal("99.00"), 1, 0, EtatOffre.NEUF));
            System.out.println("ERREUR : le doublon aurait du etre refuse");
        } catch (RegleMetierException e) {
            System.out.println("Doublon refuse : " + e.getMessage());
        }

        Offre a1 = dao.trouverParId(o.getId()).orElseThrow();
        Offre a2 = dao.trouverParId(o.getId()).orElseThrow();
        a1.setPrix(new BigDecimal("140000.00"));
        dao.modifier(a1);
        System.out.println("Modification 1 OK, version = " + a1.getVersion());

        a2.setPrix(new BigDecimal("130000.00"));
        try {
            dao.modifier(a2);
            System.out.println("ERREUR : le conflit aurait du etre detecte");
        } catch (RegleMetierException e) {
            System.out.println("Modification 2 refusee : " + e.getMessage());
        }
        System.out.println("Prix final : " + dao.trouverParId(o.getId()).orElseThrow().getPrix());

        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate("DELETE FROM offre WHERE id = " + o.getId());
            st.executeUpdate("DELETE FROM produit WHERE id = " + p.getId());
            st.executeUpdate("DELETE FROM categorie WHERE id = " + cat.getId());
            st.executeUpdate("DELETE FROM boutique WHERE id = " + b.getId());
            st.executeUpdate("DELETE FROM utilisateur WHERE id = " + userId);
        }
        System.out.println("Nettoyage fait.");
    }

    private static long creerUtilisateur(long t) throws Exception {
        String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) "
                + "VALUES (?, ?, ?, ?, 'VENDEUR')";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, "Vendeur Test");
            ps.setString(2, "test" + t + "@exemple.sn");
            ps.setString(3, "x");
            ps.setString(4, "x");
            ps.executeUpdate();
            try (ResultSet r = ps.getGeneratedKeys()) {
                r.next();
                return r.getLong(1);
            }
        }
    }
}