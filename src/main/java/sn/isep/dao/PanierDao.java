package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import sn.isep.modele.LignePanier;
import sn.isep.modele.Panier;
import sn.isep.util.Connexion;

/** Acces JDBC au panier du client et a ses lignes (EF-16). */
public class PanierDao {

    /** Cree le panier d'un client (un seul panier par client). */
    public Panier creer(long utilisateurId) throws SQLException {
        String sql = "INSERT INTO panier (utilisateur_id) VALUES (?)";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, utilisateurId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                Panier p = new Panier();
                p.setId(rs.getLong(1));
                p.setUtilisateurId(utilisateurId);
                return p;
            }
        }
    }

    /** Retrouve le panier d'un client, avec ses lignes. */
    public Optional<Panier> trouverParUtilisateur(long utilisateurId) throws SQLException {
        String sql = "SELECT id, utilisateur_id, date_mise_a_jour FROM panier WHERE utilisateur_id = ?";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Panier p = new Panier();
                p.setId(rs.getLong("id"));
                p.setUtilisateurId(rs.getLong("utilisateur_id"));
                p.setDateMiseAJour(rs.getTimestamp("date_mise_a_jour").toLocalDateTime());
                p.getLignes().addAll(listerLignes(cn, p.getId()));
                return Optional.of(p);
            }
        }
    }

    /** Ajoute une offre au panier ; si elle y est deja, la quantite augmente. */
    public void ajouterLigne(long panierId, long offreId, int quantite) throws SQLException {
        String sql = "INSERT INTO ligne_panier (panier_id, offre_id, quantite) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE quantite = quantite + ?";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            ps.setLong(2, offreId);
            ps.setInt(3, quantite);
            ps.setInt(4, quantite);
            ps.executeUpdate();
            toucher(cn, panierId);
        }
    }

    /** Remplace la quantite d'une ligne. */
    public void modifierQuantite(long panierId, long offreId, int quantite) throws SQLException {
        String sql = "UPDATE ligne_panier SET quantite = ? WHERE panier_id = ? AND offre_id = ?";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, quantite);
            ps.setLong(2, panierId);
            ps.setLong(3, offreId);
            ps.executeUpdate();
            toucher(cn, panierId);
        }
    }

    /** Retire une offre du panier. */
    public void retirerLigne(long panierId, long offreId) throws SQLException {
        String sql = "DELETE FROM ligne_panier WHERE panier_id = ? AND offre_id = ?";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            ps.setLong(2, offreId);
            ps.executeUpdate();
            toucher(cn, panierId);
        }
    }

    /** Vide le panier. */
    public void vider(long panierId) throws SQLException {
        String sql = "DELETE FROM ligne_panier WHERE panier_id = ?";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            ps.executeUpdate();
            toucher(cn, panierId);
        }
    }
    /** Vide le panier dans une transaction deja ouverte. */
    public void vider(Connection cn, long panierId) throws SQLException {
        String sql = "DELETE FROM ligne_panier WHERE panier_id = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            ps.executeUpdate();
        }
    }

    private List<LignePanier> listerLignes(Connection cn, long panierId) throws SQLException {
        String sql = "SELECT id, panier_id, offre_id, quantite FROM ligne_panier WHERE panier_id = ?";
        List<LignePanier> lignes = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lignes.add(new LignePanier(rs.getLong("id"), rs.getLong("panier_id"),
                            rs.getLong("offre_id"), rs.getInt("quantite")));
                }
            }
        }
        return lignes;
    }

    private void toucher(Connection cn, long panierId) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "UPDATE panier SET date_mise_a_jour = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setLong(1, panierId);
            ps.executeUpdate();
        }
    }
}