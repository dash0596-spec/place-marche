package sn.isep.modele;

import java.util.LinkedHashMap;
import java.util.Map;

/** Fiche produit generale (table produit + produit_attribut). */
public class Produit {

    private Long id;
    private Long categorieId;
    private String nom;
    private String description;
    private String marque;
    /** Attributs libres : couleur, taille, matiere... (table produit_attribut). */
    private Map<String, String> attributs = new LinkedHashMap<>();

    public Produit() {
    }

    public Produit(Long categorieId, String nom, String description, String marque) {
        this.categorieId = categorieId;
        this.nom = nom;
        this.description = description;
        this.marque = marque;
    }

    public void ajouterAttribut(String nomAttribut, String valeur) {
        attributs.put(nomAttribut, valeur);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCategorieId() { return categorieId; }
    public void setCategorieId(Long categorieId) { this.categorieId = categorieId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getMarque() { return marque; }
    public void setMarque(String marque) { this.marque = marque; }

    public Map<String, String> getAttributs() { return attributs; }
    public void setAttributs(Map<String, String> attributs) { this.attributs = attributs; }

    @Override
    public String toString() {
        return "Produit{id=" + id + ", nom='" + nom + "', marque='" + marque + "', attributs=" + attributs + "}";
    }
}