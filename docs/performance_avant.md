# Mesures de performance : avant

Donnees de test : 50000 produits, 100000 offres, 60000 commandes, 100000 mouvements de stock.

Mediane de 5 executions (apres 1 execution de rechauffement).

| Requete | Mediane (ms) | Plan : table / index / lignes examinees |
|---|---|---|
| Catalogue par fourchette de prix (etat, active, prix) | 95,74 | o / AUCUN (parcours complet) / 99880 |
| Recherche de produit par prefixe de nom | 53,68 | produit / AUCUN (parcours complet) / 48827 |
| Recherche a facettes : categorie + prix | 43,34 | p / fk_produit_categorie / 2500 ; o / fk_offre_produit / 1 |
| Tableau de bord : commandes payees sur 7 jours | 48,24 | commande / AUCUN (parcours complet) / 58525 |
| Journal de stock sur une periode de 3 jours | 73,60 | mouvement_stock / AUCUN (parcours complet) / 99900 |
