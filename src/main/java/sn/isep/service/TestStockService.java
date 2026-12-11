package sn.isep.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import sn.isep.dao.BoutiqueDao;
import sn.isep.dao.CategorieDao;
import sn.isep.dao.MouvementStockDao;
import sn.isep.dao.OffreDao;
import sn.isep.dao.ProduitDao;
import sn.isep.modele.Boutique;
import sn.isep.modele.Categorie;
import sn.isep.modele.EtatOffre;
import sn.isep.modele.Offre;
import sn.isep.modele.Produit;
import sn.isep.modele.TypeMouvement;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Essai manuel du StockService : entree, reservation, sortie refusee, liberation, ajustement. */
public class TestStockService {

    public static void main(String[] args) throws Exception {
        long t = System.currentTimeMillis();
        long userId = creerUtilisateur(t);
        Boutique b = new BoutiqueDao().creer(new Boutique(userId, "Boutique stock " + t, "Essai", "Wave 77"));
        Categorie cat = new CategorieDao().creer(new Categorie(null, "Cat " + t, null));
        Produit p = new ProduitDao().creer(new Produit(cat.getId(), "Produit " + t, "Essai", "MarqueTest"));
        OffreDao offreDao = new OffreDao();
        Offre o = offreDao.creer(new Offre(b.getId(), p.getId(), new BigDecimal("5000.00"), 10, 2, EtatOffre.NEUF));

        StockService service = new StockService();
        afficher(offreDao, o.getId(), "Depart");

        service.appliquer(o.getId(), TypeMouvement.ENTREE, 5, "Reapprovisionnement");
        afficher(offreDao, o.getId(), "Apres ENTREE 5");

        service.appliquer(o.getId(), TypeMouvement.RESERVATION, 4, "Commande en cours");
        afficher(offreDao, o.getId(), "Apres RESERVATION 4");

        try {
            service.appliquer(o.getId(), TypeMouvement.SORTIE, 20, "Trop grand");
            System.out.println("ERREUR : la sortie aurait du etre refusee");
        } catch (RegleMetierException e) {
            System.out.println("SORTIE 20 refusee : " + e.getMessage());
        }

        service.appliquer(o.getId(), TypeMouvement.LIBERATION, 1, "Commande annulee");
        afficher(offreDao, o.getId(), "Apres LIBERATION 1");

        service.appliquer(o.getId(), TypeMouvement.AJUSTEMENT, -2, "Inventaire : 2 articles casses");
        afficher(offreDao, o.getId(), "Apres AJUSTEMENT -2");

        System.out.println("Journal (" + new MouvementStockDao().listerParOffre(o.getId()).size() + " lignes) :");
        new MouvementStockDao().listerParOffre(o.getId()).forEach(m -> System.out.println("  " + m));

        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate("DELETE FROM offre WHERE id = " + o.getId());
            st.executeUpdate("DELETE FROM produit WHERE id = " + p.getId());
            st.executeUpdate("DELETE FROM categorie WHERE id = " + cat.getId());
            st.executeUpdate("DELETE FROM boutique WHERE id = " + b.getId());
            st.executeUpdate("DELETE FROM utilisateur WHERE id = " + userId);
        }
        System.out.println("Nettoyage fait.");
    }

    private static void afficher(OffreDao dao, long id, String titre) throws Exception {
        Offre o = dao.trouverParId(id).orElseThrow();
        System.out.println(titre + " : physique=" + o.getStockPhysique() + ", reserve=" + o.getStockReserve()
                + ", disponible=" + o.getStockDisponible() + ", version=" + o.getVersion());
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