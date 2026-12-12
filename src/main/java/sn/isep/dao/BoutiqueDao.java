package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import sn.isep.modele.Boutique;
import sn.isep.modele.StatutBoutique;
import sn.isep.util.Connexion;

/** Acces a la table boutique (JDBC, requetes preparees). */
public class BoutiqueDao {

    private static final String COLONNES =
            "id, proprietaire_id, nom, description, coordonnees_reversement, statut, taux_commission";

    /** Enregistre la boutique et renseigne son id genere par MySQL. */
    public Boutique creer(Boutique b) throws SQLException {
        String sql = "INSERT INTO boutique "
                + "(proprietaire_id, nom, description, coordonnees_reversement, statut, taux_commission) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, b.getProprietaireId());
            ps.setString(2, b.getNom());
            ps.setString(3, b.getDescription());
            ps.setString(4, b.getCoordonneesReversement());
            ps.setString(5, b.getStatut().name());
            ps.setBigDecimal(6, b.getTauxCommission());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    b.setId(cles.getLong(1));
                }
            }
        }
        return b;
    }

    public Optional<Boutique> trouverParId(long id) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE id = ?";
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(convertir(rs)) : Optional.empty();
            }
        }
    }

    public List<Boutique> trouverParProprietaire(long proprietaireId) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE proprietaire_id = ? ORDER BY nom";
        List<Boutique> resultat = new ArrayList<>();
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, proprietaireId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.add(convertir(rs));
                }
            }
        }
        return resultat;
    }

    /** Change le statut (validation, suspension). Retourne true si la boutique existe. */
    public boolean changerStatut(long id, StatutBoutique statut) throws SQLException {
        String sql = "UPDATE boutique SET statut = ? WHERE id = ?";
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    /** Lecture dans une transaction deja ouverte (utilisee par les services). */
    public Optional<Boutique> trouverParId(Connection cn, long id) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE id = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(convertir(rs)) : Optional.empty();
            }
        }
    }

    /** Change le statut dans une transaction deja ouverte. */
    public boolean changerStatut(Connection cn, long id, StatutBoutique statut) throws SQLException {
        String sql = "UPDATE boutique SET statut = ? WHERE id = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            return ps.executeUpdate() == 1;
        }
    }
    private Boutique convertir(ResultSet rs) throws SQLException {
        Boutique b = new Boutique();
        b.setId(rs.getLong("id"));
        b.setProprietaireId(rs.getLong("proprietaire_id"));
        b.setNom(rs.getString("nom"));
        b.setDescription(rs.getString("description"));
        b.setCoordonneesReversement(rs.getString("coordonnees_reversement"));
        b.setStatut(StatutBoutique.valueOf(rs.getString("statut")));
        b.setTauxCommission(rs.getBigDecimal("taux_commission"));
        return b;
    }
}