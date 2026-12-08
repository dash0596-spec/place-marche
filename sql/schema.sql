-- ============================================================
-- Place de marche multi-vendeurs - schema.sql (MySQL 8)
-- Jalon J1 : modele relationnel issu du diagramme de classes
-- Rejouable : le script supprime puis recree toutes les tables.
-- Lancement : mysql -u root -p < schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS place_marche
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE place_marche;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS avis;
DROP TABLE IF EXISTS evenement_suivi;
DROP TABLE IF EXISTS expedition;
DROP TABLE IF EXISTS remboursement;
DROP TABLE IF EXISTS paiement;
DROP TABLE IF EXISTS ligne_commande;
DROP TABLE IF EXISTS sous_commande;
DROP TABLE IF EXISTS commande;
DROP TABLE IF EXISTS ligne_panier;
DROP TABLE IF EXISTS panier;
DROP TABLE IF EXISTS mouvement_stock;
DROP TABLE IF EXISTS offre;
DROP TABLE IF EXISTS produit_attribut;
DROP TABLE IF EXISTS produit;
DROP TABLE IF EXISTS categorie;
DROP TABLE IF EXISTS boutique;
DROP TABLE IF EXISTS adresse;
DROP TABLE IF EXISTS utilisateur;
SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- Module A : comptes et vendeurs
-- ------------------------------------------------------------
CREATE TABLE utilisateur (
  id                 BIGINT       NOT NULL AUTO_INCREMENT,
  nom                VARCHAR(100) NOT NULL,
  email              VARCHAR(150) NOT NULL,
  mot_de_passe_hache VARCHAR(255) NOT NULL,           -- RG-15 : PBKDF2, jamais en clair
  sel                VARCHAR(64)  NOT NULL,
  telephone          VARCHAR(30),
  role               ENUM('CLIENT','VENDEUR','ADMIN') NOT NULL DEFAULT 'CLIENT',
  date_inscription   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_utilisateur_email (email)             -- EF-01 : e-mail unique
) ENGINE=InnoDB;

CREATE TABLE adresse (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  utilisateur_id BIGINT       NOT NULL,
  libelle        VARCHAR(60)  NOT NULL,
  rue            VARCHAR(200) NOT NULL,
  ville          VARCHAR(100) NOT NULL,
  pays           VARCHAR(100) NOT NULL,
  par_defaut     TINYINT(1)   NOT NULL DEFAULT 0,     -- une seule par defaut : verifie dans le service
  PRIMARY KEY (id),
  CONSTRAINT fk_adresse_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id)
) ENGINE=InnoDB;

CREATE TABLE boutique (
  id                      BIGINT       NOT NULL AUTO_INCREMENT,
  proprietaire_id         BIGINT       NOT NULL,
  nom                     VARCHAR(120) NOT NULL,
  description             TEXT,
  coordonnees_reversement VARCHAR(255) NOT NULL,
  statut                  ENUM('EN_ATTENTE','VALIDEE','SUSPENDUE') NOT NULL DEFAULT 'EN_ATTENTE',
  taux_commission         DECIMAL(5,4) NULL,          -- NULL = on remonte a la categorie (RG-08). 0.0800 = 8 %
  PRIMARY KEY (id),
  UNIQUE KEY uq_boutique_nom (nom),
  CONSTRAINT fk_boutique_proprietaire FOREIGN KEY (proprietaire_id) REFERENCES utilisateur (id),
  CONSTRAINT ck_boutique_taux CHECK (taux_commission IS NULL OR (taux_commission >= 0 AND taux_commission <= 1))
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Module B : catalogue
-- ------------------------------------------------------------
CREATE TABLE categorie (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  parent_id       BIGINT       NULL,                  -- auto-association : arbre de categories (EF-05)
  nom             VARCHAR(100) NOT NULL,
  taux_commission DECIMAL(5,4) NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_categorie_parent FOREIGN KEY (parent_id) REFERENCES categorie (id),
  CONSTRAINT ck_categorie_taux CHECK (taux_commission IS NULL OR (taux_commission >= 0 AND taux_commission <= 1))
) ENGINE=InnoDB;

CREATE TABLE produit (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  categorie_id BIGINT       NOT NULL,
  nom          VARCHAR(200) NOT NULL,
  description  TEXT,
  marque       VARCHAR(100),
  PRIMARY KEY (id),
  CONSTRAINT fk_produit_categorie FOREIGN KEY (categorie_id) REFERENCES categorie (id)
) ENGINE=InnoDB;

-- Map<String,String> attributs : une ligne par attribut (couleur, taille, matiere...)
CREATE TABLE produit_attribut (
  produit_id    BIGINT       NOT NULL,
  nom_attribut  VARCHAR(50)  NOT NULL,
  valeur        VARCHAR(100) NOT NULL,
  PRIMARY KEY (produit_id, nom_attribut),
  CONSTRAINT fk_attribut_produit FOREIGN KEY (produit_id) REFERENCES produit (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE offre (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  boutique_id    BIGINT        NOT NULL,
  produit_id     BIGINT        NOT NULL,
  prix           DECIMAL(12,2) NOT NULL,
  stock_physique INT           NOT NULL DEFAULT 0,
  stock_reserve  INT           NOT NULL DEFAULT 0,
  seuil_alerte   INT           NOT NULL DEFAULT 0,
  etat           ENUM('NEUF','OCCASION') NOT NULL,
  active         TINYINT(1)    NOT NULL DEFAULT 1,
  version        INT           NOT NULL DEFAULT 0,    -- RG-07 : verrouillage optimiste
  PRIMARY KEY (id),
  UNIQUE KEY uq_offre_boutique_produit_etat (boutique_id, produit_id, etat),   -- RG-02
  CONSTRAINT fk_offre_boutique FOREIGN KEY (boutique_id) REFERENCES boutique (id),
  CONSTRAINT fk_offre_produit  FOREIGN KEY (produit_id)  REFERENCES produit (id),
  CONSTRAINT ck_offre_prix     CHECK (prix >= 0),
  CONSTRAINT ck_offre_stock    CHECK (stock_physique >= 0 AND stock_reserve >= 0
                                      AND stock_reserve <= stock_physique)       -- RG-03 : disponible jamais negatif
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Module D : stocks (composition Offre -> MouvementStock)
-- ------------------------------------------------------------
CREATE TABLE mouvement_stock (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  offre_id       BIGINT       NOT NULL,
  type           ENUM('ENTREE','SORTIE','RESERVATION','LIBERATION','AJUSTEMENT') NOT NULL,
  quantite       INT          NOT NULL,               -- signee pour AJUSTEMENT
  date_mouvement DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  motif          VARCHAR(255),
  PRIMARY KEY (id),
  CONSTRAINT fk_mouvement_offre FOREIGN KEY (offre_id) REFERENCES offre (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Module E : panier et commandes
-- ------------------------------------------------------------
CREATE TABLE panier (
  id                  BIGINT   NOT NULL AUTO_INCREMENT,
  utilisateur_id      BIGINT   NOT NULL,
  date_mise_a_jour    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_panier_utilisateur (utilisateur_id),  -- 0..1 panier par client
  CONSTRAINT fk_panier_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur (id)
) ENGINE=InnoDB;

CREATE TABLE ligne_panier (
  id        BIGINT NOT NULL AUTO_INCREMENT,
  panier_id BIGINT NOT NULL,
  offre_id  BIGINT NOT NULL,
  quantite  INT    NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_ligne_panier (panier_id, offre_id),
  CONSTRAINT fk_ligne_panier_panier FOREIGN KEY (panier_id) REFERENCES panier (id) ON DELETE CASCADE,
  CONSTRAINT fk_ligne_panier_offre  FOREIGN KEY (offre_id)  REFERENCES offre (id),
  CONSTRAINT ck_ligne_panier_qte    CHECK (quantite > 0)
) ENGINE=InnoDB;

CREATE TABLE commande (
  id                   BIGINT   NOT NULL AUTO_INCREMENT,
  client_id            BIGINT   NOT NULL,
  adresse_livraison_id BIGINT   NOT NULL,
  date_creation        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  statut               ENUM('EN_ATTENTE_PAIEMENT','PAYEE','EXPIREE','ANNULEE','LIVREE')
                       NOT NULL DEFAULT 'EN_ATTENTE_PAIEMENT',
  PRIMARY KEY (id),
  CONSTRAINT fk_commande_client  FOREIGN KEY (client_id)            REFERENCES utilisateur (id),
  CONSTRAINT fk_commande_adresse FOREIGN KEY (adresse_livraison_id) REFERENCES adresse (id)
) ENGINE=InnoDB;

CREATE TABLE sous_commande (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  commande_id BIGINT NOT NULL,
  boutique_id BIGINT NOT NULL,
  statut      ENUM('EN_ATTENTE','PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE','ANNULEE')
              NOT NULL DEFAULT 'EN_ATTENTE',
  PRIMARY KEY (id),
  UNIQUE KEY uq_sous_commande (commande_id, boutique_id),   -- EF-17 : une par vendeur
  CONSTRAINT fk_sous_commande_commande FOREIGN KEY (commande_id) REFERENCES commande (id) ON DELETE CASCADE,
  CONSTRAINT fk_sous_commande_boutique FOREIGN KEY (boutique_id) REFERENCES boutique (id)
) ENGINE=InnoDB;

CREATE TABLE ligne_commande (
  id               BIGINT        NOT NULL AUTO_INCREMENT,
  sous_commande_id BIGINT        NOT NULL,
  offre_id         BIGINT        NOT NULL,
  quantite         INT           NOT NULL,
  prix_unitaire    DECIMAL(12,2) NOT NULL,            -- RG-05 : prix fige a la commande
  taux_commission  DECIMAL(5,4)  NOT NULL,            -- taux fige (RG-08)
  PRIMARY KEY (id),
  CONSTRAINT fk_ligne_commande_sous FOREIGN KEY (sous_commande_id) REFERENCES sous_commande (id) ON DELETE CASCADE,
  CONSTRAINT fk_ligne_commande_offre FOREIGN KEY (offre_id) REFERENCES offre (id),
  CONSTRAINT ck_ligne_commande CHECK (quantite > 0 AND prix_unitaire >= 0
                                      AND taux_commission >= 0 AND taux_commission <= 1)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Module F : paiement et remboursement
-- ------------------------------------------------------------
CREATE TABLE paiement (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  commande_id    BIGINT        NOT NULL,
  id_transaction VARCHAR(100)  NOT NULL,
  montant        DECIMAL(12,2) NOT NULL,
  statut         ENUM('EN_ATTENTE','REUSSI','ECHEC','REMBOURSE') NOT NULL DEFAULT 'EN_ATTENTE',
  date_paiement  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_paiement_transaction (id_transaction),      -- RG-10 : idempotence
  CONSTRAINT fk_paiement_commande FOREIGN KEY (commande_id) REFERENCES commande (id),
  CONSTRAINT ck_paiement_montant CHECK (montant > 0)
) ENGINE=InnoDB;

CREATE TABLE remboursement (
  id                  BIGINT        NOT NULL AUTO_INCREMENT,
  paiement_id         BIGINT        NOT NULL,
  montant             DECIMAL(12,2) NOT NULL,
  date_remboursement  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_remboursement_paiement (paiement_id),       -- 0..1 : remboursement total (RG-11)
  CONSTRAINT fk_remboursement_paiement FOREIGN KEY (paiement_id) REFERENCES paiement (id),
  CONSTRAINT ck_remboursement_montant CHECK (montant > 0)
) ENGINE=InnoDB;

-- ------------------------------------------------------------
-- Module G : livraison, suivi, avis
-- ------------------------------------------------------------
CREATE TABLE expedition (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  sous_commande_id BIGINT       NOT NULL,
  transporteur     VARCHAR(100) NOT NULL,
  numero_suivi     VARCHAR(100) NOT NULL,
  date_creation    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_expedition_sous_commande (sous_commande_id),   -- 0..1 expedition par sous-commande
  CONSTRAINT fk_expedition_sous FOREIGN KEY (sous_commande_id) REFERENCES sous_commande (id)
) ENGINE=InnoDB;

CREATE TABLE evenement_suivi (
  id            BIGINT   NOT NULL AUTO_INCREMENT,
  expedition_id BIGINT   NOT NULL,
  statut        ENUM('PREPAREE','EXPEDIEE','EN_TRANSIT','LIVREE','ECHEC') NOT NULL,
  horodatage    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_evenement_expedition FOREIGN KEY (expedition_id) REFERENCES expedition (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE avis (
  id                BIGINT   NOT NULL AUTO_INCREMENT,
  ligne_commande_id BIGINT   NOT NULL,
  note              TINYINT  NOT NULL,
  commentaire       TEXT,
  date_avis         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_avis_ligne (ligne_commande_id),             -- RG-14 : un seul avis par ligne
  CONSTRAINT fk_avis_ligne FOREIGN KEY (ligne_commande_id) REFERENCES ligne_commande (id),
  CONSTRAINT ck_avis_note CHECK (note BETWEEN 1 AND 5)
) ENGINE=InnoDB;
