package sn.isep.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;

import sn.isep.modele.Categorie;
import sn.isep.util.Connexion;

/** Essai manuel du CategorieDao : cree un petit arbre puis le supprime. */
public class TestCategorieDao {

    public static void main(String[] args) throws Exception {
        CategorieDao dao = new CategorieDao();
        long t = System.currentTimeMillis();

        Categorie racine = dao.creer(new Categorie(null, "Electronique " + t, new BigDecimal("0.0800")));
        Categorie enfant = dao.creer(new Categorie(racine.getId(), "Telephones " + t, null));
        System.out.println("Racine  : " + racine);
        System.out.println("Enfant  : " + enfant);

        System.out.println("Enfants de la racine : " + dao.listerEnfants(racine.getId()));
        System.out.println("Relue   : " + dao.trouverParId(enfant.getId()).orElseThrow());
        System.out.println("Taux racine : " + dao.trouverParId(racine.getId()).orElseThrow().getTauxCommission());

        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate("DELETE FROM categorie WHERE id = " + enfant.getId());
            st.executeUpdate("DELETE FROM categorie WHERE id = " + racine.getId());
        }
        System.out.println("Nettoyage fait.");
    }
}