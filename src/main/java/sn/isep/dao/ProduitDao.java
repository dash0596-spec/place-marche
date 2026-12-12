package sn.isep.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import sn.isep.modele.Produit;
import sn.isep.util.Connexion;

/** Acces aux tables produit et produit_attribut. */
public class ProduitDao {

    private static final String COLONNES = "id, categorie_id, nom, description, marque";

    /** Enregistre le produit et ses attributs dans UNE transaction (tout ou rien). */
    public Produit creer(Produit p) throws SQLException {
        String sqlProduit = "INSERT INTO produit (categorie_id, nom, description, marque) VALUES (?, ?, ?, ?)";
        String sqlAttribut = "INSERT INTO produit_attribut (produit_id, nom_attribut, valeur) VALUES (?, ?, ?)";
        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(sqlProduit, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, p.getCategorieId());
                    ps.setString(2, p.getNom());
                    ps.setString(3, p.getDescription());
                    ps.setString(4, p.getMarque());
                    ps.executeUpdate();
                    try (ResultSet cles = ps.getGeneratedKeys()) {
                        if (cles.next()) {
                            p.setId(cles.getLong(1));
                        }
                    }
                }
                try (PreparedStatement pa = cn.prepareStatement(sqlAttribut)) {
                    for (Map.Entry<String, String> e : p.getAttributs().entrySet()) {
                        pa.setLong(1, p.getId());
                        pa.setString(2, e.getKey());
                        pa.setString(3, e.getValue());
                        pa.addBatch();
                    }
                    pa.executeBatch();
                }
                cn.commit();
            } catch (SQLException e) {
                cn.rollback();
                throw e;
            }
        }
        return p;
    }

    public Optional<Produit> trouverParId(long id) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM produit WHERE id = ?";
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Produit p = convertir(rs);
                p.setAttributs(chargerAttributs(cn, p.getId()));
                return Optional.of(p);
            }
        }
    }

    /** Recherche par mot-cle dans le nom ou la marque (EF recherche). */
    public List<Produit> rechercher(String motCle) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM produit WHERE nom LIKE ? OR marque LIKE ? ORDER BY nom";
        List<Produit> resultat = new ArrayList<>();
        try (Connection cn = Connexion.ouvrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            String motif = "%" + motCle + "%";
            ps.setString(1, motif);
            ps.setString(2, motif);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Produit p = convertir(rs);
                    p.setAttributs(chargerAttributs(cn, p.getId()));
                    resultat.add(p);
                }
            }
        }
        return resultat;
    }

    private Map<String, String> chargerAttributs(Connection cn, long produitId) throws SQLException {
        Map<String, String> attributs = new LinkedHashMap<>();
        String sql = "SELECT nom_attribut, valeur FROM produit_attribut WHERE produit_id = ? ORDER BY nom_attribut";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, produitId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    attributs.put(rs.getString("nom_attribut"), rs.getString("valeur"));
                }
            }
        }
        return attributs;
    }

    private Produit convertir(ResultSet rs) throws SQLException {
        Produit p = new Produit();
        p.setId(rs.getLong("id"));
        p.setCategorieId(rs.getLong("categorie_id"));
        p.setNom(rs.getString("nom"));
        p.setDescription(rs.getString("description"));
        p.setMarque(rs.getString("marque"));
        return p;
    }
}