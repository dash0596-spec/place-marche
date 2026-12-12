package sn.isep.modele;

import java.math.BigDecimal;

public class LigneCommande {
    private Long id;
    private long sousCommandeId;
    private long offreId;
    private int quantite;
    private BigDecimal prixUnitaire;
    private BigDecimal tauxCommission;

    public LigneCommande(Long id, long sousCommandeId, long offreId, int quantite,
                         BigDecimal prixUnitaire, BigDecimal tauxCommission) {
        this.id = id;
        this.sousCommandeId = sousCommandeId;
        this.offreId = offreId;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.tauxCommission = tauxCommission;
    }

    public Long getId() { return id; }
    public long getSousCommandeId() { return sousCommandeId; }
    public long getOffreId() { return offreId; }
    public int getQuantite() { return quantite; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public BigDecimal getTauxCommission() { return tauxCommission; }

    public BigDecimal getTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }
}
