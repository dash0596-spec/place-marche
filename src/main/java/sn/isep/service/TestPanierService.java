package sn.isep.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import sn.isep.dao.BoutiqueDao;
import sn.isep.dao.CategorieDao;
import sn.isep.dao.OffreDao;
import sn.isep.dao.ProduitDao;
import sn.isep.modele.Boutique;
import sn.isep.modele.Categorie;
import sn.isep.modele.EtatOffre;
import sn.isep.modele.Offre;
import sn.isep.modele.Panier;
import sn.isep.modele.Produit;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Essai manuel du service panier : RG-04 (stock disponible = 7). */
public class TestPanierService {

    interface Action {
        void executer() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        long t = System.currentTimeMillis();
        long vendeurId = creerUtilisateur(t, "vendeur", "VENDEUR");
        long clientId = creerUtilisateur(t, "client", "CLIENT");

        Boutique b = new BoutiqueDao().creer(
                new Boutique(vendeurId, "Boutique service " + t, "Essai", "Wave 77"));
        Categorie cat = new CategorieDao().creer(new Categorie(null, "Cat " + t, null));
        Produit p = new ProduitDao().creer(
                new Produit(cat.getId(), "Produit " + t, "Essai", "MarqueTest"));
        Offre o = new OffreDao().creer(
                new Offre(b.getId(), p.getId(), new BigDecimal("50000.00"), 7, 2, EtatOffre.NEUF));
        System.out.println("Stock disponible de l'offre : " + o.getStockDisponible());

        PanierService service = new PanierService();

        tenter("Ajout de 5", () -> service.ajouterOffre(clientId, o.getId(), 5));
        afficher(service, clientId);

        tenter("Ajout de 5 de plus (10 > 7)", () -> service.ajouterOffre(clientId, o.getId(), 5));
        afficher(service, clientId);

        tenter("Ajout de 2 de plus (7 <= 7)", () -> service.ajouterOffre(clientId, o.getId(), 2));
        afficher(service, clientId);

        tenter("Ajout de 1 de plus (8 > 7)", () -> service.ajouterOffre(clientId, o.getId(), 1));
        tenter("Ajout de 0", () -> service.ajouterOffre(clientId, o.getId(), 0));
        tenter("Offre inexistante", () -> service.ajouterOffre(clientId, 999999999L, 1));

        tenter("Modification a 3", () -> service.modifierQuantite(clientId, o.getId(), 3));
        afficher(service, clientId);

        tenter("Modification a 9 (9 > 7)", () -> service.modifierQuantite(clientId, o.getId(), 9));
        afficher(service, clientId);

        long panierId = service.voirPanier(clientId).getId();
        try (Connection cn = Connexion.ouvrir()) {
            supprimer(cn, "DELETE FROM ligne_panier WHERE panier_id = ?", panierId);
            supprimer(cn, "DELETE FROM panier WHERE id = ?", panierId);
            supprimer(cn, "DELETE FROM offre WHERE id = ?", o.getId());
            supprimer(cn, "DELETE FROM produit WHERE id = ?", p.getId());
            supprimer(cn, "DELETE FROM categorie WHERE id = ?", cat.getId());
            supprimer(cn, "DELETE FROM boutique WHERE id = ?", b.getId());
            supprimer(cn, "DELETE FROM utilisateur WHERE id = ?", clientId);
            supprimer(cn, "DELETE FROM utilisateur WHERE id = ?", vendeurId);
        }
        System.out.println("Nettoyage fait.");
    }

    private static void tenter(String titre, Action action) throws Exception {
        try {
            action.executer();
            System.out.println(titre + " : ACCEPTE");
        } catch (RegleMetierException e) {
            System.out.println(titre + " : REFUSE -> " + e.getMessage());
        }
    }

    private static void afficher(PanierService service, long clientId) throws SQLException {
        Panier p = service.voirPanier(clientId);
        int total = p.getLignes().stream().mapToInt(l -> l.getQuantite()).sum();
        System.out.println("   => quantite dans le panier : " + total);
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