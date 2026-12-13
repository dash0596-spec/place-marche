package sn.isep.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Ecritures de la commande, des sous-commandes et des lignes (EF-17).
 *  Toutes les methodes utilisent la connexion de la transaction en cours. */
public class CommandeDao {

    /** RG-08 : taux par defaut de la plateforme (10 %). */
    public static final BigDecimal TAUX_PAR_DEFAUT = new BigDecimal("0.1000");

    public long insererCommande(Connection cn, long clientId, long adresseLivraisonId)
            throws SQLException {
        String sql = "INSERT INTO commande (client_id, adresse_livraison_id) VALUES (?, ?)";
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, clientId);
            ps.setLong(2, adresseLivraisonId);
            ps.executeUpdate();
            return cleGeneree(ps);
        }
    }

    public long insererSousCommande(Connection cn, long commandeId, long boutiqueId)
            throws SQLException {
        String sql = "INSERT INTO sous_commande (commande_id, boutique_id) VALUES (?, ?)";
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, commandeId);
            ps.setLong(2, boutiqueId);
            ps.executeUpdate();
            return cleGeneree(ps);
        }
    }

    /** RG-05 : le prix unitaire et le taux sont figes dans la ligne. */
    public void insererLigne(Connection cn, long sousCommandeId, long offreId, int quantite,
                             BigDecimal prixUnitaire, BigDecimal tauxCommission)
            throws SQLException {
        String sql = "INSERT INTO ligne_commande "
                + "(sous_commande_id, offre_id, quantite, prix_unitaire, taux_commission) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, sousCommandeId);
            ps.setLong(2, offreId);
            ps.setInt(3, quantite);
            ps.setBigDecimal(4, prixUnitaire);
            ps.setBigDecimal(5, tauxCommission);
            ps.executeUpdate();
        }
    }

    /** RG-08 : taux de la boutique, sinon celui de la categorie, sinon 10 %. */
    public BigDecimal tauxApplicable(Connection cn, long offreId) throws SQLException {
        String sql = "SELECT b.taux_commission, c.taux_commission FROM offre o "
                + "JOIN boutique b ON b.id = o.boutique_id "
                + "JOIN produit p ON p.id = o.produit_id "
                + "JOIN categorie c ON c.id = p.categorie_id "
                + "WHERE o.id = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal tauxBoutique = rs.getBigDecimal(1);
                    if (tauxBoutique != null) {
                        return tauxBoutique;
                    }
                    BigDecimal tauxCategorie = rs.getBigDecimal(2);
                    if (tauxCategorie != null) {
                        return tauxCategorie;
                    }
                }
            }
        }
        return TAUX_PAR_DEFAUT;
    }

    private long cleGeneree(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            rs.next();
            return rs.getLong(1);
        }
    }
}