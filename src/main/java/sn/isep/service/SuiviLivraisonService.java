package sn.isep.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import sn.isep.modele.EtapeSuivi;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/**
 * Expedition via un transporteur et suivi de livraison.
 * Etapes autorisees : EXPEDIEE -> EN_TRANSIT -> LIVREE ; ECHEC possible depuis EXPEDIEE ou EN_TRANSIT,
 * puis relance en EN_TRANSIT. LIVREE termine le suivi.
 * Quand toutes les sous-commandes d'une commande sont LIVREE, la commande passe LIVREE.
 */
public class SuiviLivraisonService {

    private static final Map<EtapeSuivi, Set<EtapeSuivi>> SUIVANTES = new EnumMap<>(EtapeSuivi.class);
    static {
        SUIVANTES.put(EtapeSuivi.PREPAREE, EnumSet.of(EtapeSuivi.EXPEDIEE));
        SUIVANTES.put(EtapeSuivi.EXPEDIEE, EnumSet.of(EtapeSuivi.EN_TRANSIT, EtapeSuivi.ECHEC));
        SUIVANTES.put(EtapeSuivi.EN_TRANSIT, EnumSet.of(EtapeSuivi.LIVREE, EtapeSuivi.ECHEC));
        SUIVANTES.put(EtapeSuivi.ECHEC, EnumSet.of(EtapeSuivi.EN_TRANSIT));
        SUIVANTES.put(EtapeSuivi.LIVREE, EnumSet.noneOf(EtapeSuivi.class));
    }

    private final Transporteur transporteur;

    public SuiviLivraisonService(Transporteur transporteur) {
        this.transporteur = transporteur;
    }

    /** Le vendeur expedie une sous-commande en preparation : envoi chez le transporteur + premier evenement. */
    public String expedier(long sousCommandeId) {
        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(
                        "UPDATE sous_commande SET statut = 'EXPEDIEE' WHERE id = ? AND statut = 'EN_PREPARATION'")) {
                    ps.setLong(1, sousCommandeId);
                    if (ps.executeUpdate() != 1) {
                        throw new RegleMetierException("Seule une sous-commande en preparation peut etre expediee.");
                    }
                }
                String numero = transporteur.creerEnvoi(sousCommandeId);
                long expeditionId;
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO expedition (sous_commande_id, transporteur, numero_suivi) VALUES (?, ?, ?)",
                        java.sql.Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, sousCommandeId);
                    ps.setString(2, transporteur.nom());
                    ps.setString(3, numero);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        expeditionId = rs.getLong(1);
                    }
                }
                evenement(cn, expeditionId, EtapeSuivi.EXPEDIEE);
                cn.commit();
                return numero;
            } catch (RuntimeException | SQLException e) {
                cn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Expedition impossible", e);
        }
    }

    /** Enregistre un evenement de suivi (appele par le transporteur ou son simulateur). */
    public void enregistrer(long sousCommandeId, EtapeSuivi etape) {
        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                long expeditionId;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT id FROM expedition WHERE sous_commande_id = ? FOR UPDATE")) {
                    ps.setLong(1, sousCommandeId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new RegleMetierException("Aucune expedition pour cette sous-commande.");
                        expeditionId = rs.getLong(1);
                    }
                }
                EtapeSuivi derniere = derniereEtape(cn, expeditionId);
                if (!SUIVANTES.get(derniere).contains(etape)) {
                    throw new RegleMetierException("Etape impossible : " + derniere + " -> " + etape + ".");
                }
                evenement(cn, expeditionId, etape);
                if (etape == EtapeSuivi.LIVREE) {
                    marquerLivree(cn, sousCommandeId);
                }
                cn.commit();
            } catch (RuntimeException | SQLException e) {
                cn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Enregistrement du suivi impossible", e);
        }
    }

    private EtapeSuivi derniereEtape(Connection cn, long expeditionId) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT statut FROM evenement_suivi WHERE expedition_id = ? ORDER BY horodatage DESC, id DESC LIMIT 1")) {
            ps.setLong(1, expeditionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? EtapeSuivi.valueOf(rs.getString(1)) : EtapeSuivi.PREPAREE;
            }
        }
    }

    private void evenement(Connection cn, long expeditionId, EtapeSuivi etape) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "INSERT INTO evenement_suivi (expedition_id, statut) VALUES (?, ?)")) {
            ps.setLong(1, expeditionId);
            ps.setString(2, etape.name());
            ps.executeUpdate();
        }
    }

    private void marquerLivree(Connection cn, long sousCommandeId) throws SQLException {
        long commandeId;
        try (PreparedStatement ps = cn.prepareStatement(
                "UPDATE sous_commande SET statut = 'LIVREE' WHERE id = ? AND statut = 'EXPEDIEE'")) {
            ps.setLong(1, sousCommandeId);
            if (ps.executeUpdate() != 1) {
                throw new RegleMetierException("La sous-commande n'est pas au statut expediee.");
            }
        }
        try (PreparedStatement ps = cn.prepareStatement("SELECT commande_id FROM sous_commande WHERE id = ?")) {
            ps.setLong(1, sousCommandeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                commandeId = rs.getLong(1);
            }
        }
        try (PreparedStatement ps = cn.prepareStatement(
                "UPDATE commande SET statut = 'LIVREE' WHERE id = ? AND NOT EXISTS "
              + "(SELECT 1 FROM sous_commande WHERE commande_id = ? AND statut <> 'LIVREE' AND statut <> 'ANNULEE')")) {
            ps.setLong(1, commandeId);
            ps.setLong(2, commandeId);
            ps.executeUpdate();
        }
    }
}
