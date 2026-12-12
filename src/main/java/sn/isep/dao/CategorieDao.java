package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import sn.isep.modele.Categorie;
import sn.isep.util.Connexion;

/** Acces a la table categorie. */
public class CategorieDao {

    private static final String COLONNES = "id, parent_id, nom, taux_commission";

    public Categorie creer(Categorie c) throws SQLException {
        String sql = "INSERT INTO categorie (parent_id, nom, taux_commission) VALUES (?, ?, ?)";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (c.getParentId() == null) {
                ps.setNull(1, Types.BIGINT);
            } else {
                ps.setLong(1, c.getParentId());
            }
            ps.setString(2, c.getNom());
            ps.setBigDecimal(3, c.getTauxCommission());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    c.setId(cles.getLong(1));
                }
            }
        }
        return c;
    }

    public Optional<Categorie> trouverParId(long id) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM categorie WHERE id = ?";
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(convertir(rs)) : Optional.empty();
            }
        }
    }

    /** Liste les sous-categories d'une categorie ; parentId = null donne les categories racines. */
    public List<Categorie> listerEnfants(Long parentId) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM categorie WHERE "
                + (parentId == null ? "parent_id IS NULL" : "parent_id = ?") + " ORDER BY nom";
        List<Categorie> resultat = new ArrayList<>();
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            if (parentId != null) {
                ps.setLong(1, parentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.add(convertir(rs));
                }
            }
        }
        return resultat;
    }

    private Categorie convertir(ResultSet rs) throws SQLException {
        Categorie c = new Categorie();
        c.setId(rs.getLong("id"));
        long parent = rs.getLong("parent_id");
        c.setParentId(rs.wasNull() ? null : parent);
        c.setNom(rs.getString("nom"));
        c.setTauxCommission(rs.getBigDecimal("taux_commission"));
        return c;
    }
}