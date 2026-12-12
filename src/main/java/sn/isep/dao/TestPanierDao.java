package sn.isep.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import sn.isep.modele.Boutique;
import sn.isep.modele.Categorie;
import sn.isep.modele.EtatOffre;
import sn.isep.modele.Offre;
import sn.isep.modele.Panier;
import sn.isep.modele.Produit;
import sn.isep.util.Connexion;

/** Essai manuel du panier : ajout, cumul, modification, retrait, doublon (EF-16). */
public class TestPanierDao {

    public static void main(String[] args) throws Exception {
        long t = System.currentTimeMillis();
        long vendeurId = creerUtilisateur(t, "vendeur", "VENDEUR");
        long clientId = creerUtilisateur(t, "client", "CLIENT");

        Boutique b = new BoutiqueDao().creer(
                new Boutique(vendeurId, "Boutique panier " + t, "Essai", "Wave 77"));
        Categorie cat = new CategorieDao().creer(new Categorie(null, "Cat " + t, null));
        Produit p = new ProduitDao().creer(
                new Produit(cat.getId(), "Produit " + t, "Essai", "MarqueTest"));
        Offre o = new OffreDao().creer(
                new Offre(b.getId(), p.getId(), new BigDecimal("150000.00"), 10, 2, EtatOffre.NEUF));

        PanierDao dao = new PanierDao();
        Panier panier = dao.creer(clientId);
        System.out.println("Panier cree, id = " + panier.getId());

        dao.ajouterLigne(panier.getId(), o.getId(), 2);
        afficher(dao, clientId, "Apres ajout de 2");

        dao.ajouterLigne(panier.getId(), o.getId(), 3);
        afficher(dao, clientId, "Apres ajout de 3 (cumul)");

        dao.modifierQuantite(panier.getId(), o.getId(), 1);
        afficher(dao, clientId, "Apres modification a 1");

        try {
            dao.creer(clientId);
            System.out.println("ERREUR : un 2e panier aurait du etre refuse");
        } catch (SQLException e) {
            System.out.println("2e panier refuse : " + e.getMessage());
        }

        dao.retirerLigne(panier.getId(), o.getId());
        afficher(dao, clientId, "Apres retrait");

        try (Connection cn = Connexion.ouvrir()) {
            supprimer(cn, "DELETE FROM ligne_panier WHERE panier_id = ?", panier.getId());
            supprimer(cn, "DELETE FROM panier WHERE id = ?", panier.getId());
            supprimer(cn, "DELETE FROM offre WHERE id = ?", o.getId());
            supprimer(cn, "DELETE FROM produit WHERE id = ?", p.getId());
            supprimer(cn, "DELETE FROM categorie WHERE id = ?", cat.getId());
            supprimer(cn, "DELETE FROM boutique WHERE id = ?", b.getId());
            supprimer(cn, "DELETE FROM utilisateur WHERE id = ?", clientId);
            supprimer(cn, "DELETE FROM utilisateur WHERE id = ?", vendeurId);
        }
        System.out.println("Nettoyage fait.");
    }

    private static void afficher(PanierDao dao, long clientId, String titre) throws SQLException {
        Panier p = dao.trouverParUtilisateur(clientId).orElseThrow();
        System.out.print(titre + " : " + p.getLignes().size() + " ligne(s)");
        p.getLignes().forEach(l ->
                System.out.print(" [offre " + l.getOffreId() + " x" + l.getQuantite() + "]"));
        System.out.println();
    }

    private static void supprimer(Connection cn, String sql, long id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private static long creerUtilisateur(long t, String prefixe, String role) throws SQLException {
        String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, prefixe + " test");
            ps.setString(2, prefixe + t + "@exemple.sn");
            ps.setString(3, "x");
            ps.setString(4, "x");
            ps.setString(5, role);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}