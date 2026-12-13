package sn.isep.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import sn.isep.dao.CommandeDao;
import sn.isep.dao.MouvementStockDao;
import sn.isep.dao.OffreDao;
import sn.isep.dao.PanierDao;
import sn.isep.modele.Commande;
import sn.isep.modele.LigneCommande;
import sn.isep.modele.LignePanier;
import sn.isep.modele.MouvementStock;
import sn.isep.modele.Offre;
import sn.isep.modele.Panier;
import sn.isep.modele.SousCommande;
import sn.isep.modele.StatutCommande;
import sn.isep.modele.StatutSousCommande;
import sn.isep.modele.TypeMouvement;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Passage de commande (EF-17) : une seule transaction, tout ou rien. */
public class CommandeService {

    private final PanierDao panierDao = new PanierDao();
    private final OffreDao offreDao = new OffreDao();
    private final CommandeDao commandeDao = new CommandeDao();
    private final MouvementStockDao mouvementDao = new MouvementStockDao();

    /**
     * Transforme le panier du client en commande, decoupee par vendeur.
     * RG-05 : prix et taux figes. RG-03/RG-07 : le stock est reserve.
     */
    public Commande passerCommande(long clientId, long adresseLivraisonId) throws SQLException {
        Panier panier = panierDao.trouverParUtilisateur(clientId)
                .orElseThrow(() -> new RegleMetierException("Votre panier est vide."));
        if (panier.getLignes().isEmpty()) {
            throw new RegleMetierException("Votre panier est vide.");
        }

        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                long commandeId = commandeDao.insererCommande(cn, clientId, adresseLivraisonId);
                Commande commande = new Commande(commandeId, clientId, adresseLivraisonId,
                        LocalDateTime.now(), StatutCommande.EN_ATTENTE_PAIEMENT);
                Map<Long, SousCommande> parBoutique = new LinkedHashMap<>();

                for (LignePanier lp : panier.getLignes()) {
                    long offreId = lp.getOffreId();
                    int quantite = lp.getQuantite();

                    Offre offre = offreDao.trouverParId(cn, offreId)
                            .orElseThrow(() -> new RegleMetierException("Offre introuvable : " + offreId));
                    if (!offre.isActive()) {
                        throw new RegleMetierException("Une offre de votre panier n'est plus disponible.");
                    }
                    if (quantite > offre.getStockDisponible()) {
                        throw new RegleMetierException("RG-03 : stock insuffisant pour l'offre " + offreId
                                + " (" + offre.getStockDisponible() + " disponible, " + quantite + " demande).");
                    }

                    // Reservation du stock (verrou optimiste RG-07 dans mettreAJourStock)
                    offre.setStockReserve(offre.getStockReserve() + quantite);
                    offreDao.mettreAJourStock(cn, offre);
                    mouvementDao.inserer(cn, new MouvementStock(offreId, TypeMouvement.RESERVATION,
                            quantite, "Commande " + commandeId));

                    // Une sous-commande par vendeur (EF-17)
                    long boutiqueId = offre.getBoutiqueId();
                    SousCommande sc = parBoutique.get(boutiqueId);
                    if (sc == null) {
                        long scId = commandeDao.insererSousCommande(cn, commandeId, boutiqueId);
                        sc = new SousCommande(scId, commandeId, boutiqueId, StatutSousCommande.EN_ATTENTE);
                        parBoutique.put(boutiqueId, sc);
                        commande.getSousCommandes().add(sc);
                    }

                    // RG-05 et RG-08 : prix et taux figes dans la ligne
                    BigDecimal prix = offre.getPrix();
                    BigDecimal taux = commandeDao.tauxApplicable(cn, offreId);
                    commandeDao.insererLigne(cn, sc.getId(), offreId, quantite, prix, taux);
                    sc.getLignes().add(new LigneCommande(null, sc.getId(), offreId, quantite, prix, taux));
                }

                panierDao.vider(cn, panier.getId());
                cn.commit();
                return commande;
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
    }
}