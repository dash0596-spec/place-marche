package sn.isep.service;

import java.sql.Connection;
import java.sql.SQLException;

import sn.isep.dao.MouvementStockDao;
import sn.isep.dao.OffreDao;
import sn.isep.modele.MouvementStock;
import sn.isep.modele.Offre;
import sn.isep.modele.TypeMouvement;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Regles de gestion du stock. Chaque operation est une transaction : tout ou rien. */
public class StockService {

    private final OffreDao offreDao = new OffreDao();
    private final MouvementStockDao mouvementDao = new MouvementStockDao();

    /**
     * Applique un mouvement sur une offre : met a jour les stocks ET ecrit le journal,
     * dans la meme transaction (composition Offre -> MouvementStock).
     * quantite : positive, sauf pour AJUSTEMENT (positive ou negative, mais pas zero).
     */
    public MouvementStock appliquer(long offreId, TypeMouvement type, int quantite, String motif)
            throws SQLException {
        if (quantite == 0 || (type != TypeMouvement.AJUSTEMENT && quantite < 0)) {
            throw new RegleMetierException("Quantite invalide pour un mouvement " + type + " : " + quantite);
        }
        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                Offre o = offreDao.trouverParId(cn, offreId)
                        .orElseThrow(() -> new RegleMetierException("Offre introuvable : " + offreId));

                switch (type) {
                    case ENTREE:
                        o.setStockPhysique(o.getStockPhysique() + quantite);
                        break;
                    case SORTIE:
                        if (quantite > o.getStockDisponible()) {
                            throw new RegleMetierException("RG-03 : stock disponible insuffisant ("
                                    + o.getStockDisponible() + " disponible, " + quantite + " demande).");
                        }
                        o.setStockPhysique(o.getStockPhysique() - quantite);
                        break;
                    case RESERVATION:
                        if (quantite > o.getStockDisponible()) {
                            throw new RegleMetierException("RG-03 : stock disponible insuffisant pour reserver ("
                                    + o.getStockDisponible() + " disponible, " + quantite + " demande).");
                        }
                        o.setStockReserve(o.getStockReserve() + quantite);
                        break;
                    case LIBERATION:
                        if (quantite > o.getStockReserve()) {
                            throw new RegleMetierException("On ne peut pas liberer plus que le stock reserve ("
                                    + o.getStockReserve() + ").");
                        }
                        o.setStockReserve(o.getStockReserve() - quantite);
                        break;
                    case AJUSTEMENT:
                        if (o.getStockPhysique() + quantite < o.getStockReserve()) {
                            throw new RegleMetierException(
                                    "RG-03 : l'ajustement rendrait le stock inferieur au stock reserve.");
                        }
                        o.setStockPhysique(o.getStockPhysique() + quantite);
                        break;
                    default:
                        throw new IllegalStateException("Type inconnu : " + type);
                }

                offreDao.mettreAJourStock(cn, o);
                MouvementStock m = mouvementDao.inserer(cn, new MouvementStock(offreId, type, quantite, motif));
                cn.commit();
                return m;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }
}