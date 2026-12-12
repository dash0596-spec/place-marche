package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import sn.isep.modele.LigneCommande;
import sn.isep.modele.SousCommande;
import sn.isep.modele.StatutSousCommande;
import sn.isep.util.Connexion;

public class SousCommandeDao {

    private static final String SELECT = "SELECT id, commande_id, boutique_id, statut FROM sous_commande ";

    public Optional<SousCommande> trouverParId(long id) {
        try (Connection cn = Connexion.ouvrir()) {
            return trouverParId(cn, id);
        } catch (SQLException e) {
            throw new RuntimeException("Lecture de la sous-commande impossible", e);
        }
    }

    public Optional<SousCommande> trouverParId(Connection cn, long id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SELECT + "WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                SousCommande sc = convertir(rs);
                chargerLignes(cn, sc);
                return Optional.of(sc);
            }
        }
    }

    /** Sous-commandes d'une boutique, les plus recentes d'abord (liste sans les lignes). */
    public List<SousCommande> listerParBoutique(long boutiqueId) {
        List<SousCommande> res = new ArrayList<>();
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(SELECT + "WHERE boutique_id = ? ORDER BY id DESC")) {
            ps.setLong(1, boutiqueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) res.add(convertir(rs));
            }
            for (SousCommande sc : res) chargerLignes(cn, sc);
        } catch (SQLException e) {
            throw new RuntimeException("Liste des sous-commandes impossible", e);
        }
        return res;
    }

    /** Change le statut seulement si le statut actuel est bien 'de'. Renvoie false sinon. */
    public boolean changerStatut(Connection cn, long id, StatutSousCommande de, StatutSousCommande vers)
            throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "UPDATE sous_commande SET statut = ? WHERE id = ? AND statut = ?")) {
            ps.setString(1, vers.name());
            ps.setLong(2, id);
            ps.setString(3, de.name());
            return ps.executeUpdate() == 1;
        }
    }

    public void insererExpedition(Connection cn, long sousCommandeId, String transporteur, String numeroSuivi)
            throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "INSERT INTO expedition (sous_commande_id, transporteur, numero_suivi) VALUES (?, ?, ?)")) {
            ps.setLong(1, sousCommandeId);
            ps.setString(2, transporteur);
            ps.setString(3, numeroSuivi);
            ps.executeUpdate();
        }
    }

    private void chargerLignes(Connection cn, SousCommande sc) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT id, sous_commande_id, offre_id, quantite, prix_unitaire, taux_commission "
                        + "FROM ligne_commande WHERE sous_commande_id = ?")) {
            ps.setLong(1, sc.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sc.getLignes().add(new LigneCommande(rs.getLong(1), rs.getLong(2), rs.getLong(3),
                            rs.getInt(4), rs.getBigDecimal(5), rs.getBigDecimal(6)));
                }
            }
        }
    }

    private SousCommande convertir(ResultSet rs) throws SQLException {
        return new SousCommande(rs.getLong("id"), rs.getLong("commande_id"), rs.getLong("boutique_id"),
                StatutSousCommande.valueOf(rs.getString("statut")));
    }
}
