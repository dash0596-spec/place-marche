package sn.isep.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import sn.isep.util.Connexion;

/** Lecture du catalogue vu par un client : offres actives, boutique validée, stock disponible. */
public class CatalogueDao {

    /** Une ligne du catalogue (une offre avec le nom du produit et de la boutique). */
    public record LigneCatalogue(long offreId, String produit, String marque, String boutique,
                                 BigDecimal prix, String etat, int disponible) {
    }

    private static final int LIMITE = 200;

    /** Offres dont le nom ou la marque du produit contient le mot-clé (vide = tout), les moins chères d'abord. */
    public List<LigneCatalogue> rechercher(String motCle) throws SQLException {
        String sql = "SELECT o.id, p.nom, p.marque, b.nom, o.prix, o.etat, o.stock_physique - o.stock_reserve "
                + "FROM offre o JOIN produit p ON p.id = o.produit_id JOIN boutique b ON b.id = o.boutique_id "
                + "WHERE o.active = 1 AND b.statut = 'VALIDEE' AND o.stock_physique - o.stock_reserve > 0 "
                + "AND (p.nom LIKE ? OR p.marque LIKE ?) ORDER BY o.prix, o.id LIMIT " + LIMITE;
        String motif = "%" + (motCle == null ? "" : motCle.trim()) + "%";
        List<LigneCatalogue> lignes = new ArrayList<>();
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, motif);
            ps.setString(2, motif);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lignes.add(new LigneCatalogue(rs.getLong(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getBigDecimal(5), rs.getString(6), rs.getInt(7)));
                }
            }
        }
        return lignes;
    }

    /** Détails d'offres précises (pour le panier), même si elles ne sont plus en vente. */
    public Map<Long, LigneCatalogue> trouverParIds(Collection<Long> ids) throws SQLException {
        Map<Long, LigneCatalogue> resultat = new HashMap<>();
        if (ids.isEmpty()) {
            return resultat;
        }
        String marques = String.join(", ", ids.stream().map(x -> "?").toList());
        String sql = "SELECT o.id, p.nom, p.marque, b.nom, o.prix, o.etat, o.stock_physique - o.stock_reserve "
                + "FROM offre o JOIN produit p ON p.id = o.produit_id JOIN boutique b ON b.id = o.boutique_id "
                + "WHERE o.id IN (" + marques + ")";
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            int i = 1;
            for (Long id : ids) {
                ps.setLong(i++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.put(rs.getLong(1), new LigneCatalogue(rs.getLong(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getBigDecimal(5), rs.getString(6), rs.getInt(7)));
                }
            }
        }
        return resultat;
    }
}
