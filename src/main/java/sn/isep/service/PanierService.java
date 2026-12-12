package sn.isep.service;

import java.sql.SQLException;
import java.util.Optional;

import sn.isep.dao.OffreDao;
import sn.isep.dao.PanierDao;
import sn.isep.modele.LignePanier;
import sn.isep.modele.Offre;
import sn.isep.modele.Panier;
import sn.isep.util.RegleMetierException;

/** Regles de gestion du panier du client (EF-16, RG-04). */
public class PanierService {

    private final PanierDao panierDao = new PanierDao();
    private final OffreDao offreDao = new OffreDao();

    /** Retourne le panier du client (le cree s'il n'existe pas encore). */
    public Panier voirPanier(long utilisateurId) throws SQLException {
        return obtenirOuCreer(utilisateurId);
    }

    /** Ajoute une offre au panier (RG-04 : jamais plus que le stock disponible). */
    public void ajouterOffre(long utilisateurId, long offreId, int quantite) throws SQLException {
        if (quantite <= 0) {
            throw new RegleMetierException("La quantite doit etre superieure a 0.");
        }
        Offre offre = chargerOffreActive(offreId);
        Panier panier = obtenirOuCreer(utilisateurId);
        int total = quantiteDansPanier(panier, offreId) + quantite;
        verifierStock(offre, total);
        panierDao.ajouterLigne(panier.getId(), offreId, quantite);
    }

    /** Remplace la quantite d'une offre deja dans le panier (0 ou moins : on la retire). */
    public void modifierQuantite(long utilisateurId, long offreId, int quantite) throws SQLException {
        Panier panier = obtenirOuCreer(utilisateurId);
        if (quantiteDansPanier(panier, offreId) == 0) {
            throw new RegleMetierException("Cette offre n'est pas dans votre panier.");
        }
        if (quantite <= 0) {
            panierDao.retirerLigne(panier.getId(), offreId);
            return;
        }
        Offre offre = chargerOffreActive(offreId);
        verifierStock(offre, quantite);
        panierDao.modifierQuantite(panier.getId(), offreId, quantite);
    }

    public void retirerOffre(long utilisateurId, long offreId) throws SQLException {
        Panier panier = obtenirOuCreer(utilisateurId);
        panierDao.retirerLigne(panier.getId(), offreId);
    }

    public void viderPanier(long utilisateurId) throws SQLException {
        Panier panier = obtenirOuCreer(utilisateurId);
        panierDao.vider(panier.getId());
    }

    private Panier obtenirOuCreer(long utilisateurId) throws SQLException {
        Optional<Panier> existant = panierDao.trouverParUtilisateur(utilisateurId);
        if (existant.isPresent()) {
            return existant.get();
        }
        return panierDao.creer(utilisateurId);
    }

    private Offre chargerOffreActive(long offreId) throws SQLException {
        Optional<Offre> offre = offreDao.trouverParId(offreId);
        if (offre.isEmpty()) {
            throw new RegleMetierException("Offre introuvable.");
        }
        if (!offre.get().isActive()) {
            throw new RegleMetierException("Cette offre n'est plus disponible.");
        }
        return offre.get();
    }

    private int quantiteDansPanier(Panier panier, long offreId) {
        for (LignePanier ligne : panier.getLignes()) {
            if (ligne.getOffreId() == offreId) {
                return ligne.getQuantite();
            }
        }
        return 0;
    }

    private void verifierStock(Offre offre, int quantiteTotale) {
        int disponible = offre.getStockDisponible();
        if (quantiteTotale > disponible) {
            throw new RegleMetierException("RG-04 : quantite demandee (" + quantiteTotale
                    + ") superieure au stock disponible (" + disponible + ").");
        }
    }
}