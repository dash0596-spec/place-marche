package sn.isep.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import sn.isep.dao.PanierDao;
import sn.isep.modele.ArticleDemande;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/**
 * Passage de commande : une seule transaction pour
 * commande + une sous-commande par boutique (EF-17) + lignes (prix et commission figes, RG-05, RG-08)
 * + reservation du stock (RG-03). Si un article echoue, tout est annule.
 */
public class PassageCommandeService {

    private static final BigDecimal TAUX_PAR_DEFAUT = new BigDecimal("0.1000");

    /** Cree la commande a partir d'articles. Renvoie l'id de la commande. */
    public long passer(long clientId, long adresseId, List<ArticleDemande> articles) {
        return passer(clientId, adresseId, articles, null);
    }

    /**
     * Comme passer(...), et si panierId n'est pas null, vide ce panier dans la MEME transaction :
     * la commande est creee et le panier vide ensemble, ou rien du tout.
     */
    public long passer(long clientId, long adresseId, List<ArticleDemande> articles, Long panierId) {
        if (articles == null || articles.isEmpty()) {
            throw new RegleMetierException("Le panier est vide.");
        }
        // Fusionne les doublons et trie par offre (ordre stable : evite les blocages entre transactions).
        Map<Long, Integer> quantites = new TreeMap<>();
        for (ArticleDemande a : articles) {
            if (a.getQuantite() <= 0) {
                throw new RegleMetierException("La quantite doit etre positive.");
            }
            quantites.merge(a.getOffreId(), a.getQuantite(), Integer::sum);
        }

        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                verifierAdresse(cn, clientId, adresseId);
                long commandeId = inserer(cn,
                        "INSERT INTO commande (client_id, adresse_livraison_id) VALUES (" + clientId + ", " + adresseId + ")");
                Map<Long, Long> sousParBoutique = new HashMap<>();

                for (Map.Entry<Long, Integer> e : quantites.entrySet()) {
                    long offreId = e.getKey();
                    int quantite = e.getValue();
                    try (PreparedStatement ps = cn.prepareStatement(
                            "SELECT o.prix, o.boutique_id, o.active, b.statut, b.taux_commission, c.taux_commission "
                          + "FROM offre o JOIN boutique b ON b.id = o.boutique_id "
                          + "JOIN produit p ON p.id = o.produit_id JOIN categorie c ON c.id = p.categorie_id "
                          + "WHERE o.id = ? FOR UPDATE OF o")) {
                        ps.setLong(1, offreId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                throw new RegleMetierException("Offre introuvable : " + offreId);
                            }
                            BigDecimal prix = rs.getBigDecimal(1);
                            long boutiqueId = rs.getLong(2);
                            if (!rs.getBoolean(3) || !"VALIDEE".equals(rs.getString(4))) {
                                throw new RegleMetierException("L'offre " + offreId + " n'est pas disponible a la vente.");
                            }
                            BigDecimal taux = rs.getBigDecimal(5);          // RG-08 : boutique d'abord
                            if (taux == null) taux = rs.getBigDecimal(6);   // puis categorie
                            if (taux == null) taux = TAUX_PAR_DEFAUT;       // puis 10 %

                            reserver(cn, offreId, quantite);

                            Long sousId = sousParBoutique.get(boutiqueId);
                            if (sousId == null) {
                                sousId = inserer(cn, "INSERT INTO sous_commande (commande_id, boutique_id) VALUES ("
                                        + commandeId + ", " + boutiqueId + ")");
                                sousParBoutique.put(boutiqueId, sousId);
                            }
                            try (PreparedStatement pl = cn.prepareStatement(
                                    "INSERT INTO ligne_commande (sous_commande_id, offre_id, quantite, prix_unitaire, taux_commission) "
                                  + "VALUES (?, ?, ?, ?, ?)")) {
                                pl.setLong(1, sousId);
                                pl.setLong(2, offreId);
                                pl.setInt(3, quantite);
                                pl.setBigDecimal(4, prix);
                                pl.setBigDecimal(5, taux);
                                pl.executeUpdate();
                            }
                        }
                    }
                }
                if (panierId != null) {
                    new PanierDao().vider(cn, panierId);
                }
                cn.commit();
                return commandeId;
            } catch (RuntimeException | SQLException ex) {
                cn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new RuntimeException("Passage de commande impossible", ex);
        }
    }

    private void verifierAdresse(Connection cn, long clientId, long adresseId) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM adresse WHERE id = ? AND utilisateur_id = ?")) {
            ps.setLong(1, adresseId);
            ps.setLong(2, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new RegleMetierException("Adresse de livraison invalide.");
                }
            }
        }
    }

    /** Reserve le stock : refuse si le disponible (physique - reserve) est insuffisant ; journalise le mouvement. */
    private void reserver(Connection cn, long offreId, int quantite) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "UPDATE offre SET stock_reserve = stock_reserve + ?, version = version + 1 "
              + "WHERE id = ? AND stock_physique - stock_reserve >= ?")) {
            ps.setInt(1, quantite);
            ps.setLong(2, offreId);
            ps.setInt(3, quantite);
            if (ps.executeUpdate() != 1) {
                throw new RegleMetierException("Stock insuffisant pour l'offre " + offreId + ".");
            }
        }
        try (PreparedStatement ps = cn.prepareStatement(
                "INSERT INTO mouvement_stock (offre_id, type, quantite, motif) VALUES (?, 'RESERVATION', ?, 'Commande')")) {
            ps.setLong(1, offreId);
            ps.setInt(2, quantite);
            ps.executeUpdate();
        }
    }

    private long inserer(Connection cn, String sql) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
