package sn.isep.modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Commande d'un client, decoupee en sous-commandes, une par vendeur (EF-17). */
public class Commande {
    private Long id;
    private long clientId;
    private long adresseLivraisonId;
    private LocalDateTime dateCreation;
    private StatutCommande statut;
    private final List<SousCommande> sousCommandes = new ArrayList<>();

    public Commande(Long id, long clientId, long adresseLivraisonId,
                    LocalDateTime dateCreation, StatutCommande statut) {
        this.id = id;
        this.clientId = clientId;
        this.adresseLivraisonId = adresseLivraisonId;
        this.dateCreation = dateCreation;
        this.statut = statut;
    }

    public Long getId() { return id; }
    public long getClientId() { return clientId; }
    public long getAdresseLivraisonId() { return adresseLivraisonId; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public StatutCommande getStatut() { return statut; }
    public List<SousCommande> getSousCommandes() { return sousCommandes; }

    public BigDecimal getTotal() {
        BigDecimal t = BigDecimal.ZERO;
        for (SousCommande s : sousCommandes) t = t.add(s.getTotal());
        return t;
    }
}