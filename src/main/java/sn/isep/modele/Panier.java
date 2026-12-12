package sn.isep.modele;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Panier {
    private Long id;
    private Long utilisateurId;
    private LocalDateTime dateMiseAJour;
    private List<LignePanier> lignes = new ArrayList<>();

    public Panier() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }

    public LocalDateTime getDateMiseAJour() { return dateMiseAJour; }
    public void setDateMiseAJour(LocalDateTime dateMiseAJour) { this.dateMiseAJour = dateMiseAJour; }

    public List<LignePanier> getLignes() { return lignes; }
}