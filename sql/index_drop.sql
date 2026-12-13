-- Retour a l'etat sans index d'optimisation (pour refaire la mesure de reference).
DROP INDEX idx_produit_nom ON produit;
DROP INDEX idx_offre_catalogue ON offre;
DROP INDEX idx_commande_statut_date ON commande;
DROP INDEX idx_mouvement_date ON mouvement_stock;
