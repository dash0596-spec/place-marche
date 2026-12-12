package sn.isep.modele;

public class LignePanier {
    private Long id;
    private Long panierId;
    private Long offreId;
    private int quantite;

    public LignePanier() {
    }

    public LignePanier(Long id, Long panierId, Long offreId, int quantite) {
        this.id = id;
        this.panierId = panierId;
        this.offreId = offreId;
        this.quantite = quantite;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPanierId() { return panierId; }
    public void setPanierId(Long panierId) { this.panierId = panierId; }

    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }

    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
}