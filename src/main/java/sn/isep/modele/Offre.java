package sn.isep.modele;

import java.math.BigDecimal;

/** Offre : ce qu'une boutique propose pour un produit (prix, stock). Table offre. */
public class Offre {

    private Long id;
    private Long boutiqueId;
    private Long produitId;
    private BigDecimal prix;
    private int stockPhysique;
    private int stockReserve;
    private int seuilAlerte;
    private EtatOffre etat;
    private boolean active = true;
    /** Compteur pour le verrouillage optimiste (RG-07). */
    private int version;

    public Offre() {
    }

    public Offre(Long boutiqueId, Long produitId, BigDecimal prix, int stockPhysique,
                 int seuilAlerte, EtatOffre etat) {
        this.boutiqueId = boutiqueId;
        this.produitId = produitId;
        this.prix = prix;
        this.stockPhysique = stockPhysique;
        this.seuilAlerte = seuilAlerte;
        this.etat = etat;
    }

    /** Stock vendable = stock physique - stock reserve (RG-03 : jamais negatif). */
    public int getStockDisponible() {
        return stockPhysique - stockReserve;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBoutiqueId() { return boutiqueId; }
    public void setBoutiqueId(Long boutiqueId) { this.boutiqueId = boutiqueId; }

    public Long getProduitId() { return produitId; }
    public void setProduitId(Long produitId) { this.produitId = produitId; }

    public BigDecimal getPrix() { return prix; }
    public void setPrix(BigDecimal prix) { this.prix = prix; }

    public int getStockPhysique() { return stockPhysique; }
    public void setStockPhysique(int stockPhysique) { this.stockPhysique = stockPhysique; }

    public int getStockReserve() { return stockReserve; }
    public void setStockReserve(int stockReserve) { this.stockReserve = stockReserve; }

    public int getSeuilAlerte() { return seuilAlerte; }
    public void setSeuilAlerte(int seuilAlerte) { this.seuilAlerte = seuilAlerte; }

    public EtatOffre getEtat() { return etat; }
    public void setEtat(EtatOffre etat) { this.etat = etat; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    @Override
    public String toString() {
        return "Offre{id=" + id + ", boutiqueId=" + boutiqueId + ", produitId=" + produitId
                + ", prix=" + prix + ", etat=" + etat + ", stock=" + stockPhysique
                + " (dispo " + getStockDisponible() + "), version=" + version + "}";
    }
}