package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import sn.isep.modele.EtatOffre;
import sn.isep.modele.Offre;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Acces a la table offre. */
public class OffreDao {

    private static final String COLONNES = "id, boutique_id, produit_id, prix, stock_physique, "
            + "stock_reserve, seuil_alerte, etat, active, version";

    /** Cree l'offre. Refuse le doublon (RG-02) et les valeurs interdites (RG-03). */
    public Offre creer(Offre o) throws SQLException {
        String sql = "INSERT INTO offre (boutique_id, produit_id, prix, stock_physique, stock_reserve, "
                + "seuil_alerte, etat, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, o.getBoutiqueId());
            ps.setLong(2, o.getProduitId());
            ps.setBigDecimal(3, o.getPrix());
            ps.setInt(4, o.getStockPhysique());
            ps.setInt(5, o.getStockReserve());
            ps.setInt(6, o.getSeuilAlerte());
            ps.setString(7, o.getEtat().name());
            ps.setBoolean(8, o.isActive());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    o.setId(cles.getLong(1));
                }
            }
            o.setVersion(0);
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new RegleMetierException(
                        "RG-02 : cette boutique propose deja ce produit dans cet etat.");
            }
            if (e.getErrorCode() == 3819) {
                throw new RegleMetierException(
                        "Valeurs interdites : prix >= 0 et 0 <= stock reserve <= stock physique (RG-03).");
            }
            throw e;
        }
        return o;
    }

    public Optional<Offre> trouverParId(long id) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM offre WHERE id = ?";
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(convertir(rs)) : Optional.empty();
            }
        }
    }

    public List<Offre> listerParBoutique(long boutiqueId) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM offre WHERE boutique_id = ? ORDER BY id";
        List<Offre> resultat = new ArrayList<>();
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, boutiqueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.add(convertir(rs));
                }
            }
        }
        return resultat;
    }

    /**
     * Modifie prix, seuil d'alerte et activation, avec verrouillage optimiste (RG-07) :
     * la modification n'a lieu que si la version en base est celle que l'on a lue.
     */
    public void modifier(Offre o) throws SQLException {
        String sql = "UPDATE offre SET prix = ?, seuil_alerte = ?, active = ?, version = version + 1 "
                + "WHERE id = ? AND version = ?";
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBigDecimal(1, o.getPrix());
            ps.setInt(2, o.getSeuilAlerte());
            ps.setBoolean(3, o.isActive());
            ps.setLong(4, o.getId());
            ps.setInt(5, o.getVersion());
            if (ps.executeUpdate() == 0) {
                throw new RegleMetierException(
                        "RG-07 : l'offre a ete modifiee entre-temps, rechargez-la puis recommencez.");
            }
            o.setVersion(o.getVersion() + 1);
        } catch (SQLException e) {
            if (e.getErrorCode() == 3819) {
                throw new RegleMetierException("Valeurs interdites : le prix doit etre >= 0.");
            }
            throw e;
        }
    }

    /** Lecture dans une transaction deja ouverte (utilisee par les services). */
    public Optional<Offre> trouverParId(Connection cn, long id) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM offre WHERE id = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(convertir(rs)) : Optional.empty();
            }
        }
    }

    /** Ecrit les stocks dans une transaction deja ouverte, avec verrou optimiste (RG-07) et RG-03. */
    public void mettreAJourStock(Connection cn, Offre o) throws SQLException {
        String sql = "UPDATE offre SET stock_physique = ?, stock_reserve = ?, version = version + 1 "
                + "WHERE id = ? AND version = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, o.getStockPhysique());
            ps.setInt(2, o.getStockReserve());
            ps.setLong(3, o.getId());
            ps.setInt(4, o.getVersion());
            if (ps.executeUpdate() == 0) {
                throw new RegleMetierException(
                        "RG-07 : l'offre a ete modifiee entre-temps, recommencez l'operation.");
            }
            o.setVersion(o.getVersion() + 1);
        } catch (SQLException e) {
            if (e.getErrorCode() == 3819) {
                throw new RegleMetierException("RG-03 : le stock disponible ne peut pas devenir negatif.");
            }
            throw e;
        }
    }
    private Offre convertir(ResultSet rs) throws SQLException {
        Offre o = new Offre();
        o.setId(rs.getLong("id"));
        o.setBoutiqueId(rs.getLong("boutique_id"));
        o.setProduitId(rs.getLong("produit_id"));
        o.setPrix(rs.getBigDecimal("prix"));
        o.setStockPhysique(rs.getInt("stock_physique"));
        o.setStockReserve(rs.getInt("stock_reserve"));
        o.setSeuilAlerte(rs.getInt("seuil_alerte"));
        o.setEtat(EtatOffre.valueOf(rs.getString("etat")));
        o.setActive(rs.getBoolean("active"));
        o.setVersion(rs.getInt("version"));
        return o;
    }
}