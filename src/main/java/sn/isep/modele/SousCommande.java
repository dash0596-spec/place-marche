package sn.isep.modele;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class SousCommande {
    private Long id;
    private long commandeId;
    private long boutiqueId;
    private StatutSousCommande statut;
    private final List<LigneCommande> lignes = new ArrayList<>();

    public SousCommande(Long id, long commandeId, long boutiqueId, StatutSousCommande statut) {
        this.id = id;
        this.commandeId = commandeId;
        this.boutiqueId = boutiqueId;
        this.statut = statut;
    }

    public Long getId() { return id; }
    public long getCommandeId() { return commandeId; }
    public long getBoutiqueId() { return boutiqueId; }
    public StatutSousCommande getStatut() { return statut; }
    public List<LigneCommande> getLignes() { return lignes; }

    public BigDecimal getTotal() {
        BigDecimal t = BigDecimal.ZERO;
        for (LigneCommande l : lignes) t = t.add(l.getTotal());
        return t;
    }
}
