package sn.isep.modele;

import java.time.LocalDateTime;

/** Ligne du journal de stock d'une offre (table mouvement_stock). */
public class MouvementStock {

    private Long id;
    private Long offreId;
    private TypeMouvement type;
    /** Toujours positive, sauf pour AJUSTEMENT (signee). */
    private int quantite;
    private LocalDateTime dateMouvement;
    private String motif;

    public MouvementStock() {
    }

    public MouvementStock(Long offreId, TypeMouvement type, int quantite, String motif) {
        this.offreId = offreId;
        this.type = type;
        this.quantite = quantite;
        this.motif = motif;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }

    public TypeMouvement getType() { return type; }
    public void setType(TypeMouvement type) { this.type = type; }

    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }

    public LocalDateTime getDateMouvement() { return dateMouvement; }
    public void setDateMouvement(LocalDateTime dateMouvement) { this.dateMouvement = dateMouvement; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    @Override
    public String toString() {
        return "Mouvement{" + type + " " + quantite + ", motif='" + motif + "'}";
    }
}