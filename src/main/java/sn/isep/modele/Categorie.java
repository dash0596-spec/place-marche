package sn.isep.modele;

import java.math.BigDecimal;

/** Categorie de produits, organisee en arbre (table categorie, EF-05). */
public class Categorie {

    private Long id;
    /** Categorie parente, ou null pour une categorie racine. */
    private Long parentId;
    private String nom;
    /** Taux de commission de la categorie, ou null (le taux par defaut s'applique, RG-08). */
    private BigDecimal tauxCommission;

    public Categorie() {
    }

    public Categorie(Long parentId, String nom, BigDecimal tauxCommission) {
        this.parentId = parentId;
        this.nom = nom;
        this.tauxCommission = tauxCommission;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public BigDecimal getTauxCommission() { return tauxCommission; }
    public void setTauxCommission(BigDecimal tauxCommission) { this.tauxCommission = tauxCommission; }

    @Override
    public String toString() {
        return "Categorie{id=" + id + ", nom='" + nom + "', parentId=" + parentId + "}";
    }
}