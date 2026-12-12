package sn.isep.modele;

import java.math.BigDecimal;

/** Boutique d'un vendeur (table boutique). */
public class Boutique {

    private Long id;
    private Long proprietaireId;
    private String nom;
    private String description;
    private String coordonneesReversement;
    private StatutBoutique statut = StatutBoutique.EN_ATTENTE;
    /** Taux de commission propre a la boutique, ou null (on prend alors celui de la categorie, RG-08). */
    private BigDecimal tauxCommission;

    public Boutique() {
    }

    public Boutique(Long proprietaireId, String nom, String description, String coordonneesReversement) {
        this.proprietaireId = proprietaireId;
        this.nom = nom;
        this.description = description;
        this.coordonneesReversement = coordonneesReversement;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProprietaireId() { return proprietaireId; }
    public void setProprietaireId(Long proprietaireId) { this.proprietaireId = proprietaireId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCoordonneesReversement() { return coordonneesReversement; }
    public void setCoordonneesReversement(String c) { this.coordonneesReversement = c; }

    public StatutBoutique getStatut() { return statut; }
    public void setStatut(StatutBoutique statut) { this.statut = statut; }

    public BigDecimal getTauxCommission() { return tauxCommission; }
    public void setTauxCommission(BigDecimal tauxCommission) { this.tauxCommission = tauxCommission; }

    @Override
    public String toString() {
        return "Boutique{id=" + id + ", nom='" + nom + "', statut=" + statut + "}";
    }
}
