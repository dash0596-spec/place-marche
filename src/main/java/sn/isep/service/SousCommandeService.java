package sn.isep.service;

import java.sql.Connection;
import java.sql.SQLException;

import sn.isep.dao.SousCommandeDao;
import sn.isep.modele.StatutSousCommande;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Cote vendeur : PAYEE -> EN_PREPARATION -> EXPEDIEE. */
public class SousCommandeService {

    private final SousCommandeDao dao = new SousCommandeDao();

    /** Le vendeur commence a preparer une sous-commande payee. */
    public void preparer(long sousCommandeId) {
        try (Connection cn = Connexion.ouvrir()) {
            if (!dao.changerStatut(cn, sousCommandeId, StatutSousCommande.PAYEE, StatutSousCommande.EN_PREPARATION)) {
                throw new RegleMetierException("Seule une sous-commande payee peut etre mise en preparation.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Preparation impossible", e);
        }
    }

    /** Le vendeur expedie : cree l'expedition et passe la sous-commande a EXPEDIEE, en une transaction. */
    public void expedier(long sousCommandeId, String transporteur, String numeroSuivi) {
        if (transporteur == null || transporteur.isBlank() || numeroSuivi == null || numeroSuivi.isBlank()) {
            throw new RegleMetierException("Le transporteur et le numero de suivi sont obligatoires.");
        }
        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                if (!dao.changerStatut(cn, sousCommandeId,
                        StatutSousCommande.EN_PREPARATION, StatutSousCommande.EXPEDIEE)) {
                    throw new RegleMetierException("Seule une sous-commande en preparation peut etre expediee.");
                }
                dao.insererExpedition(cn, sousCommandeId, transporteur.trim(), numeroSuivi.trim());
                cn.commit();
            } catch (RuntimeException | SQLException e) {
                cn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Expedition impossible", e);
        }
    }
}
