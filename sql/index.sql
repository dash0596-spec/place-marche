-- Jalon J4 : index d'optimisation (executes APRES la mesure de reference).
-- Les index des cles etrangeres et des cles uniques existent deja (crees par InnoDB / schema.sql).
-- Ceux-ci ciblent les requetes de lecture mesurees par BenchPerformance.

-- Recherche par prefixe de nom de produit (LIKE 'abc%')
CREATE INDEX idx_produit_nom ON produit (nom);

-- Catalogue : filtre etat + active, tri et fourchette de prix
CREATE INDEX idx_offre_catalogue ON offre (etat, active, prix);

-- Tableau de bord : commandes par statut et par date
CREATE INDEX idx_commande_statut_date ON commande (statut, date_creation);

-- Journal de stock : mouvements sur une periode
CREATE INDEX idx_mouvement_date ON mouvement_stock (date_mouvement);
