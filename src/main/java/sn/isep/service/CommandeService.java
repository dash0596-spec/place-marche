package sn.isep.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import sn.isep.dao.PanierDao;
import sn.isep.modele.ArticleDemande;
import sn.isep.modele.Commande;
import sn.isep.modele.LigneCommande;
import sn.isep.modele.LignePanier;
import sn.isep.modele.Panier;
import sn.isep.modele.SousCommande;
import sn.isep.modele.StatutCommande;
import sn.isep.modele.StatutSousCommande;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/**
 * Passage de commande depuis le panier du client (EF-17).
 * Lit le panier, puis confie la creation a PassageCommandeService : un seul moteur de commande
 * (reservation du stock RG-03, prix et commission figes RG-05/RG-08, une sous-commande par boutique,
 * tout ou rien). Le panier est vide dans la meme transaction que la commande.
 */
public class CommandeService {

    private final PanierDao panierDao = new PanierDao();
    private final PassageCommandeService moteur = new PassageCommandeService();

    /** Transforme le panier du client en commande, puis renvoie la commande relue en base. */
    public Commande passerCommande(long clientId, long adresseLivraisonId) throws SQLException {
        Panier panier = panierDao.trouverParUtilisateur(clientId)
                .orElseThrow(() -> new RegleMetierException("Votre panier est vide."));
        if (panier.getLignes().isEmpty()) {
            throw new RegleMetierException("Votre panier est vide.");
        }
        List<ArticleDemande> articles = new ArrayList<>();
        for (LignePanier lp : panier.getLignes()) {
            articles.add(new ArticleDemande(lp.getOffreId(), lp.getQuantite()));
        }
        long commandeId = moteur.passer(clientId, adresseLivraisonId, articles, panier.getId());
        return relire(commandeId, clientId, adresseLivraisonId);
    }

    /** Reconstruit la commande (sous-commandes et lignes) a partir de ce qui est enregistre. */
    private Commande relire(long commandeId, long clientId, long adresseId) throws SQLException {
        Commande commande = new Commande(commandeId, clientId, adresseId,
                LocalDateTime.now(), StatutCommande.EN_ATTENTE_PAIEMENT);
        try (Connection cn = Connexion.ouvrir()) {
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT id, boutique_id FROM sous_commande WHERE commande_id = ? ORDER BY id")) {
                ps.setLong(1, commandeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        long scId = rs.getLong(1);
                        long boutiqueId = rs.getLong(2);
                        SousCommande sc = new SousCommande(scId, commandeId, boutiqueId, StatutSousCommande.EN_ATTENTE);
                        commande.getSousCommandes().add(sc);
                    }
                }
            }
            for (SousCommande sc : commande.getSousCommandes()) {
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT offre_id, quantite, prix_unitaire, taux_commission "
                      + "FROM ligne_commande WHERE sous_commande_id = ? ORDER BY id")) {
                    ps.setLong(1, sc.getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            long offreId = rs.getLong(1);
                            int quantite = rs.getInt(2);
                            BigDecimal prix = rs.getBigDecimal(3);
                            BigDecimal taux = rs.getBigDecimal(4);
                            sc.getLignes().add(new LigneCommande(null, sc.getId(), offreId, quantite, prix, taux));
                        }
                    }
                }
            }
        }
        return commande;
    }
}
