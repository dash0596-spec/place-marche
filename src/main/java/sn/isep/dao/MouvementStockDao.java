package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import sn.isep.modele.MouvementStock;
import sn.isep.modele.TypeMouvement;
import sn.isep.util.Connexion;

/** Acces a la table mouvement_stock. */
public class MouvementStockDao {

    /** Insere dans une transaction deja ouverte (la connexion est geree par le service). */
    public MouvementStock inserer(Connection cn, MouvementStock m) throws SQLException {
        String sql = "INSERT INTO mouvement_stock (offre_id, type, quantite, motif) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, m.getOffreId());
            ps.setString(2, m.getType().name());
            ps.setInt(3, m.getQuantite());
            ps.setString(4, m.getMotif());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    m.setId(cles.getLong(1));
                }
            }
        }
        return m;
    }

    public List<MouvementStock> listerParOffre(long offreId) throws SQLException {
        String sql = "SELECT id, offre_id, type, quantite, date_mouvement, motif "
                + "FROM mouvement_stock WHERE offre_id = ? ORDER BY id";
        List<MouvementStock> resultat = new ArrayList<>();
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MouvementStock m = new MouvementStock();
                    m.setId(rs.getLong("id"));
                    m.setOffreId(rs.getLong("offre_id"));
                    m.setType(TypeMouvement.valueOf(rs.getString("type")));
                    m.setQuantite(rs.getInt("quantite"));
                    Timestamp ts = rs.getTimestamp("date_mouvement");
                    m.setDateMouvement(ts == null ? null : ts.toLocalDateTime());
                    m.setMotif(rs.getString("motif"));
                    resultat.add(m);
                }
            }
        }
        return resultat;
    }
}