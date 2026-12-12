package sn.isep.dao;

import java.sql.Connection;
import java.sql.Statement;

import sn.isep.modele.Categorie;
import sn.isep.modele.Produit;
import sn.isep.util.Connexion;

/** Essai manuel du ProduitDao : cree categorie + produit, relit, recherche, puis nettoie. */
public class TestProduitDao {

    public static void main(String[] args) throws Exception {
        long t = System.currentTimeMillis();
        Categorie cat = new CategorieDao().creer(new Categorie(null, "Test " + t, null));

        ProduitDao dao = new ProduitDao();
        Produit p = new Produit(cat.getId(), "Telephone " + t, "Ecran 6 pouces", "MarqueTest");
        p.ajouterAttribut("couleur", "noir");
        p.ajouterAttribut("memoire", "128 Go");
        dao.creer(p);
        System.out.println("Cree   : " + p);

        System.out.println("Relu   : " + dao.trouverParId(p.getId()).orElseThrow());
        System.out.println("Recherche 'Telephone " + t + "' : " + dao.rechercher("Telephone " + t).size() + " resultat(s)");

        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate("DELETE FROM produit WHERE id = " + p.getId());
            st.executeUpdate("DELETE FROM categorie WHERE id = " + cat.getId());
        }
        System.out.println("Nettoyage fait.");
    }
}