package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import sn.isep.util.Connexion;

/** Adresses de livraison d'un client (table adresse). */
public class AdresseClientDao {

    public record Adresse(long id, String libelle, String rue, String ville, String pays) {
        @Override
        public String toString() {
            return libelle + " : " + rue + ", " + ville + " (" + pays + ")";
        }
    }

    public List<Adresse> lister(long utilisateurId) throws SQLException {
        List<Adresse> adresses = new ArrayList<>();
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(
                "SELECT id, libelle, rue, ville, pays FROM adresse WHERE utilisateur_id = ? "
                        + "ORDER BY par_defaut DESC, id")) {
            ps.setLong(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    adresses.add(new Adresse(rs.getLong(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getString(5)));
                }
            }
        }
        return adresses;
    }

    /** Ajoute une adresse ; la première adresse d'un client devient son adresse par défaut. */
    public long creer(long utilisateurId, String libelle, String rue, String ville, String pays) throws SQLException {
        try (Connection cn = Connexion.ouvrir()) {
            boolean premiere;
            try (PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM adresse WHERE utilisateur_id = ?")) {
                ps.setLong(1, utilisateurId);
                try (ResultSet rs = ps.executeQuery()) {
                    premiere = !rs.next();
                }
            }
            try (PreparedStatement ps = cn.prepareStatement("INSERT INTO adresse "
                    + "(utilisateur_id, libelle, rue, ville, pays, par_defaut) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, utilisateurId);
                ps.setString(2, libelle);
                ps.setString(3, rue);
                ps.setString(4, ville);
                ps.setString(5, pays);
                ps.setBoolean(6, premiere);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        }
    }
}
