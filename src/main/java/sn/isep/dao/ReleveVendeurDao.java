package sn.isep.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import sn.isep.modele.ReleveVendeur;
import sn.isep.util.Connexion;

public class ReleveVendeurDao {

    private static final String SQL =
            "SELECT "
          + " COALESCE(SUM(CASE WHEN sc.statut = 'LIVREE' THEN l.quantite * l.prix_unitaire END), 0), "
          + " COALESCE(SUM(CASE WHEN sc.statut = 'LIVREE' "
          + "     THEN ROUND(l.quantite * l.prix_unitaire * l.taux_commission, 2) END), 0), "
          + " COALESCE(SUM(CASE WHEN sc.statut IN ('PAYEE','EN_PREPARATION','EXPEDIEE') "
          + "     THEN l.quantite * l.prix_unitaire END), 0), "
          + " COALESCE(SUM(CASE WHEN sc.statut IN ('PAYEE','EN_PREPARATION','EXPEDIEE') "
          + "     THEN ROUND(l.quantite * l.prix_unitaire * l.taux_commission, 2) END), 0) "
          + "FROM sous_commande sc JOIN ligne_commande l ON l.sous_commande_id = sc.id "
          + "WHERE sc.boutique_id = ?";

    public ReleveVendeur calculer(long boutiqueId) {
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(SQL)) {
            ps.setLong(1, boutiqueId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                BigDecimal a = rs.getBigDecimal(1), b = rs.getBigDecimal(2),
                           c = rs.getBigDecimal(3), d = rs.getBigDecimal(4);
                return new ReleveVendeur(boutiqueId, a, b, c, d);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Calcul du releve impossible", e);
        }
    }
}
