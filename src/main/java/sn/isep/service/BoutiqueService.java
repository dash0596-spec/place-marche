package sn.isep.service;

import java.sql.Connection;
import java.sql.SQLException;

import sn.isep.dao.BoutiqueDao;
import sn.isep.dao.UtilisateurDao;
import sn.isep.modele.Boutique;
import sn.isep.modele.StatutBoutique;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Cycle de vie d'une boutique : demande d'ouverture, validation, suspension. */
public class BoutiqueService {

    private final BoutiqueDao boutiqueDao = new BoutiqueDao();
    private final UtilisateurDao utilisateurDao = new UtilisateurDao();

    /** Un utilisateur demande l'ouverture d'une boutique : elle est EN_ATTENTE de validation. */
    public Boutique ouvrir(long proprietaireId, String nom, String description, String coordonnees)
            throws SQLException {
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom de la boutique est obligatoire.");
        }
        if (coordonnees == null || coordonnees.isBlank()) {
            throw new RegleMetierException("Les coordonnees de reversement sont obligatoires.");
        }
        if (utilisateurDao.trouverParId(proprietaireId).isEmpty()) {
            throw new RegleMetierException("Proprietaire introuvable.");
        }
        try {
            return boutiqueDao.creer(new Boutique(proprietaireId, nom.trim(), description, coordonnees.trim()));
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new RegleMetierException("Ce nom de boutique est deja pris.");
            }
            throw e;
        }
    }

    /**
     * L'administrateur valide la boutique ; le proprietaire devient VENDEUR.
     * Les deux changements se font dans la meme transaction.
     */
    public Boutique valider(long boutiqueId) throws SQLException {
        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                Boutique b = boutiqueDao.trouverParId(cn, boutiqueId)
                        .orElseThrow(() -> new RegleMetierException("Boutique introuvable."));
                if (b.getStatut() == StatutBoutique.VALIDEE) {
                    throw new RegleMetierException("Cette boutique est deja validee.");
                }
                boutiqueDao.changerStatut(cn, boutiqueId, StatutBoutique.VALIDEE);
                utilisateurDao.promouvoirVendeur(cn, b.getProprietaireId());
                cn.commit();
                b.setStatut(StatutBoutique.VALIDEE);
                return b;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /** L'administrateur suspend une boutique validee. */
    public Boutique suspendre(long boutiqueId) throws SQLException {
        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                Boutique b = boutiqueDao.trouverParId(cn, boutiqueId)
                        .orElseThrow(() -> new RegleMetierException("Boutique introuvable."));
                if (b.getStatut() != StatutBoutique.VALIDEE) {
                    throw new RegleMetierException("Seule une boutique validee peut etre suspendue.");
                }
                boutiqueDao.changerStatut(cn, boutiqueId, StatutBoutique.SUSPENDUE);
                cn.commit();
                b.setStatut(StatutBoutique.SUSPENDUE);
                return b;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }
}