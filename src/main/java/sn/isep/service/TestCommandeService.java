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
import sn.isep.dao.SousCommandeDao;
import sn.isep.modele.Boutique;
import sn.isep.modele.Categorie;
import sn.isep.modele.Commande;
import sn.isep.modele.EtatOffre;
import sn.isep.modele.LigneCommande;
import sn.isep.modele.Offre;
import sn.isep.modele.Produit;
import sn.isep.modele.SousCommande;
import sn.isep.modele.TypeMouvement;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Essai manuel du passage de commande : decoupe par vendeur, prix fige, tout ou rien. */
public class TestCommandeService {

    interface Action {
        void executer() throws Exception;
    }

    static long v1, v2, c1, c2, adresse1, adresse2;
    static long boutique1, boutique2, cat, prod1, prod2, offA, offB, offC;

    public static void main(String[] args) throws Exception {
        try {
            preparer();
            scenarioNominal();
            scenarioPanierVide();
            scenarioRollback();
        } finally {
            nettoyer();
        }
    }

    private static void preparer() throws Exception {
        long t = System.currentTimeMillis();
        v1 = creerUtilisateur(t, "vendeur1", "VENDEUR");
        v2 = creerUtilisateur(t, "vendeur2", "VENDEUR");
        c1 = creerUtilisateur(t, "client1", "CLIENT");
        c2 = creerUtilisateur(t, "client2", "CLIENT");
        adresse1 = creerAdresse(c1);
        adresse2 = creerAdresse(c2);

        boutique1 = new BoutiqueDao().creer(new Boutique(v1, "Boutique 1 " + t, "Essai", "Wave 77")).getId();
        boutique2 = new BoutiqueDao().creer(new Boutique(v2, "Boutique 2 " + t, "Essai", "Wave 78")).getId();
        cat = new CategorieDao().creer(new Categorie(null, "Cat " + t, null)).getId();
        prod1 = new ProduitDao().creer(new Produit(cat, "Produit 1 " + t, "Essai", "MarqueTest")).getId();
        prod2 = new ProduitDao().creer(new Produit(cat, "Produit 2 " + t, "Essai", "MarqueTest")).getId();

        OffreDao offres = new OffreDao();
        offA = offres.creer(new Offre(boutique1, prod1, new BigDecimal("10000.00"), 10, 2, EtatOffre.NEUF)).getId();
        offB = offres.creer(new Offre(boutique2, prod1, new BigDecimal("5000.00"), 10, 2, EtatOffre.NEUF)).getId();
        offC = offres.creer(new Offre(boutique1, prod2, new BigDecimal("2000.00"), 10, 2, EtatOffre.NEUF)).getId();
        System.out.println("Donnees de test creees (offres A=" + offA + ", B=" + offB + ", C=" + offC + ")");
    }

    private static void scenarioNominal() throws Exception {
        System.out.println("\n=== 1. Commande normale ===");
        PanierService panier = new PanierService();
        panier.ajouterOffre(c1, offA, 2);
        panier.ajouterOffre(c1, offB, 1);
        panier.ajouterOffre(c1, offC, 3);

        Commande cmd = new CommandeService().passerCommande(c1, adresse1);
        System.out.println("Commande " + cmd.getId() + " : " + cmd.getStatut() + ", "
                + cmd.getSousCommandes().size() + " sous-commande(s), total " + cmd.getTotal());
        for (SousCommande sc : cmd.getSousCommandes()) {
            System.out.println("  boutique " + sc.getBoutiqueId() + " : "
                    + sc.getLignes().size() + " ligne(s), total " + sc.getTotal());
        }
        afficherStock("A", offA);
        afficherStock("B", offB);
        afficherStock("C", offC);
        System.out.println("Panier apres commande : "
                + panier.voirPanier(c1).getLignes().size() + " ligne(s)");

        // RG-05 : on change le prix de A apres la commande
        OffreDao offres = new OffreDao();
        Offre a = offres.trouverParId(offA).orElseThrow();
        a.setPrix(new BigDecimal("12000.00"));
        offres.modifier(a);
        System.out.println("Prix de l'offre A change a 12000.00. Lignes relues :");
        for (SousCommande sc : cmd.getSousCommandes()) {
            SousCommande relue = new SousCommandeDao().trouverParId(sc.getId()).orElseThrow();
            for (LigneCommande l : relue.getLignes()) {
                System.out.println("  offre " + l.getOffreId() + " : prix fige " + l.getPrixUnitaire()
                        + ", taux " + l.getTauxCommission());
            }
        }
    }

    private static void scenarioPanierVide() throws Exception {
        System.out.println("\n=== 2. Panier vide ===");
        tenter("Commande avec panier vide", () -> new CommandeService().passerCommande(c2, adresse2));
    }

    private static void scenarioRollback() throws Exception {
        System.out.println("\n=== 3. Tout ou rien ===");
        PanierService panier = new PanierService();
        panier.ajouterOffre(c2, offC, 1);
        panier.ajouterOffre(c2, offB, 9);
        // Le stock de B baisse entre-temps : physique 5, reserve 1, disponible 4
        new StockService().appliquer(offB, TypeMouvement.SORTIE, 5, "test rollback");
        afficherStock("C (avant)", offC);

        tenter("Commande (B : 9 demandes, 4 disponibles)",
                () -> new CommandeService().passerCommande(c2, adresse2));

        afficherStock("C (apres)", offC);
        System.out.println("Commandes du client 2 : "
                + compter("SELECT COUNT(*) FROM commande WHERE client_id = ?", c2));
    }

    private static void tenter(String titre, Action action) throws Exception {
        try {
            action.executer();
            System.out.println(titre + " : ACCEPTE");
        } catch (RegleMetierException e) {
            System.out.println(titre + " : REFUSE -> " + e.getMessage());
        }
    }

    private static void afficherStock(String nom, long offreId) throws SQLException {
        Offre o = new OffreDao().trouverParId(offreId).orElseThrow();
        System.out.println("  stock " + nom + " : physique " + o.getStockPhysique()
                + ", reserve " + o.getStockReserve() + ", disponible " + o.getStockDisponible());
    }

    private static int compter(String sql, long id) throws SQLException {
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static void nettoyer() throws SQLException {
        try (Connection cn = Connexion.ouvrir()) {
            supprimer(cn, "DELETE FROM commande WHERE client_id IN (?, ?)", c1, c2);
            supprimer(cn, "DELETE FROM ligne_panier WHERE panier_id IN "
                    + "(SELECT id FROM panier WHERE utilisateur_id IN (?, ?))", c1, c2);
            supprimer(cn, "DELETE FROM panier WHERE utilisateur_id IN (?, ?)", c1, c2);
            supprimer(cn, "DELETE FROM offre WHERE id IN (?, ?, ?)", offA, offB, offC);
            supprimer(cn, "DELETE FROM produit WHERE id IN (?, ?)", prod1, prod2);
            supprimer(cn, "DELETE FROM categorie WHERE id = ?", cat);
            supprimer(cn, "DELETE FROM boutique WHERE id IN (?, ?)", boutique1, boutique2);
            supprimer(cn, "DELETE FROM adresse WHERE utilisateur_id IN (?, ?)", c1, c2);
            supprimer(cn, "DELETE FROM utilisateur WHERE id IN (?, ?, ?, ?)", v1, v2, c1, c2);
        }
        System.out.println("\nNettoyage fait.");
    }

    private static void supprimer(Connection cn, String sql, long... ids) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) {
                ps.setLong(i + 1, ids[i]);
            }
            ps.executeUpdate();
        }
    }

    private static long creerAdresse(long utilisateurId) throws SQLException {
        String sql = "INSERT INTO adresse (utilisateur_id, rue, ville, libelle, pays) VALUES (?, 'Rue 1', 'Dakar', 'Domicile', 'Senegal')";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, utilisateurId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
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