package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

import sn.isep.modele.Role;
import sn.isep.modele.Utilisateur;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Acces a la table utilisateur. */
public class UtilisateurDao {

    private static final String COLONNES =
            "id, nom, email, mot_de_passe_hache, sel, telephone, role, date_inscription";

    /** Cree le compte. Refuse un e-mail deja utilise (EF-01). */
    public Utilisateur creer(Utilisateur u) throws SQLException {
        String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, telephone, role) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getNom());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getMotDePasseHache());
            ps.setString(4, u.getSel());
            ps.setString(5, u.getTelephone());
            ps.setString(6, u.getRole().name());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    u.setId(cles.getLong(1));
                }
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new RegleMetierException("EF-01 : cet e-mail est deja utilise.");
            }
            throw e;
        }
        return u;
    }

    public Optional<Utilisateur> trouverParId(long id) throws SQLException {
        return trouver("id = ?", id, null);
    }

    public Optional<Utilisateur> trouverParEmail(String email) throws SQLException {
        return trouver("email = ?", 0, email);
    }

    /** Passe un CLIENT au role VENDEUR (ne touche pas un ADMIN). Transaction deja ouverte. */
    public boolean promouvoirVendeur(Connection cn, long id) throws SQLException {
        String sql = "UPDATE utilisateur SET role = 'VENDEUR' WHERE id = ? AND role = 'CLIENT'";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() == 1;
        }
    }

    private Optional<Utilisateur> trouver(String condition, long id, String texte) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM utilisateur WHERE " + condition;
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            if (texte != null) {
                ps.setString(1, texte);
            } else {
                ps.setLong(1, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Utilisateur u = new Utilisateur();
                u.setId(rs.getLong("id"));
                u.setNom(rs.getString("nom"));
                u.setEmail(rs.getString("email"));
                u.setMotDePasseHache(rs.getString("mot_de_passe_hache"));
                u.setSel(rs.getString("sel"));
                u.setTelephone(rs.getString("telephone"));
                u.setRole(Role.valueOf(rs.getString("role")));
                Timestamp ts = rs.getTimestamp("date_inscription");
                u.setDateInscription(ts == null ? null : ts.toLocalDateTime());
                return Optional.of(u);
            }
        }
    }
}