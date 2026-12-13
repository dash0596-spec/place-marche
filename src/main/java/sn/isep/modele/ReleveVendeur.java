package sn.isep.modele;

import java.math.BigDecimal;

/**
 * Releve d'une boutique (calcule a la demande, non stocke).
 * "Acquis" = sous-commandes LIVREE ; "en cours" = PAYEE, EN_PREPARATION, EXPEDIEE.
 * Net = brut - commission (taux fige sur chaque ligne, RG-08).
 */
public class ReleveVendeur {
    private final long boutiqueId;
    private final BigDecimal brutAcquis;
    private final BigDecimal commissionAcquise;
    private final BigDecimal brutEnCours;
    private final BigDecimal commissionEnCours;

    public ReleveVendeur(long boutiqueId, BigDecimal brutAcquis, BigDecimal commissionAcquise,
                         BigDecimal brutEnCours, BigDecimal commissionEnCours) {
        this.boutiqueId = boutiqueId;
        this.brutAcquis = brutAcquis;
        this.commissionAcquise = commissionAcquise;
        this.brutEnCours = brutEnCours;
        this.commissionEnCours = commissionEnCours;
    }

    public long getBoutiqueId() { return boutiqueId; }
    public BigDecimal getBrutAcquis() { return brutAcquis; }
    public BigDecimal getCommissionAcquise() { return commissionAcquise; }
    public BigDecimal getNetAcquis() { return brutAcquis.subtract(commissionAcquise); }
    public BigDecimal getBrutEnCours() { return brutEnCours; }
    public BigDecimal getCommissionEnCours() { return commissionEnCours; }
    public BigDecimal getNetEnCours() { return brutEnCours.subtract(commissionEnCours); }
}
