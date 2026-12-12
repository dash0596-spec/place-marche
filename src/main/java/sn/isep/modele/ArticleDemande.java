package sn.isep.modele;

/** Un article demande pour une commande : une offre et une quantite (vient du panier). */
public class ArticleDemande {
    private final long offreId;
    private final int quantite;

    public ArticleDemande(long offreId, int quantite) {
        this.offreId = offreId;
        this.quantite = quantite;
    }

    public long getOffreId() { return offreId; }
    public int getQuantite() { return quantite; }
}
