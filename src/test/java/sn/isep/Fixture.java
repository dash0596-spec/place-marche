package sn.isep;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.util.UUID;

import sn.isep.dao.BoutiqueDao;
import sn.isep.dao.CategorieDao;
import sn.isep.dao.OffreDao;
import sn.isep.dao.ProduitDao;
import sn.isep.dao.UtilisateurDao;
import sn.isep.modele.Boutique;
import sn.isep.modele.Categorie;
import sn.isep.modele.EtatOffre;
import sn.isep.modele.Offre;
import sn.isep.modele.Produit;
import sn.isep.modele.Utilisateur;
import sn.isep.util.Connexion;

/** Donnees de test : un vendeur, une boutique, un produit et une offre (stock 10), supprimes apres usage. */
public class Fixture {

    public long utilisateurId;
    public long boutiqueId;
    public long categorieId;
    public long produitId;
    public long offreId;

    public static Fixture creer() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 8);
        Fixture f = new Fixture();
        Utilisateur u = new UtilisateurDao().creer(
                new Utilisateur("Vendeur Test", "fixture-" + s + "@exemple.sn", "x", "x", null));
        Boutique b = new BoutiqueDao().creer(new Boutique(u.getId(), "Boutique fixture " + s, "Essai", "Wave 77"));
        Categorie c = new CategorieDao().creer(new Categorie(null, "Cat fixture " + s, null));
        Produit p = new ProduitDao().creer(new Produit(c.getId(), "Produit fixture " + s, "Essai", "MarqueTest"));
        Offre o = new OffreDao().creer(new Offre(b.getId(), p.getId(), new BigDecimal("1000.00"), 10, 2, EtatOffre.NEUF));
        f.utilisateurId = u.getId();
        f.boutiqueId = b.getId();
        f.categorieId = c.getId();
        f.produitId = p.getId();
        f.offreId = o.getId();
        return f;
    }

    /** Supprime les donnees dans l'ordre des cles etrangeres (les mouvements partent avec l'offre). */
    public void supprimer() throws Exception {
        executer("DELETE FROM offre WHERE boutique_id = " + boutiqueId);
        executer("DELETE FROM produit WHERE id = " + produitId);
        executer("DELETE FROM categorie WHERE id = " + categorieId);
        executer("DELETE FROM boutique WHERE id = " + boutiqueId);
        executer("DELETE FROM utilisateur WHERE id = " + utilisateurId);
    }

    public static void executer(String sql) throws Exception {
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate(sql);
        }
    }
}
