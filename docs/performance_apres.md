# Mesures de performance : apres

Donnees de test : 50000 produits, 100000 offres, 60000 commandes, 100000 mouvements de stock.

Mediane de 5 executions (apres 1 execution de rechauffement).

| Requete | Mediane (ms) | Plan : table / index / lignes examinees |
|---|---|---|
| Catalogue par fourchette de prix (etat, active, prix) | 3,75 | o / idx_offre_catalogue / 207 |
| Recherche de produit par prefixe de nom | 8,83 | produit / idx_produit_nom / 100 |
| Recherche a facettes : categorie + prix | 44,98 | p / fk_produit_categorie / 2500 ; o / fk_offre_produit / 2 |
| Tableau de bord : commandes payees sur 7 jours | 2,22 | commande / idx_commande_statut_date / 441 |
| Journal de stock sur une periode de 3 jours | 7,73 | mouvement_stock / idx_mouvement_date / 798 |
