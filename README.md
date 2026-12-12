# Place de marché multi-vendeurs

Projet en binôme 2026-2027 : place de marché multi-vendeurs avec paiement en ligne (mode test).
Java 17 (JDK), Swing ou JavaFX, JDBC, MySQL 8, Maven.

## Équipe

| Étudiante | Formation | Compte GitHub |
|---|---|---|
| Adama Faye | TS-DBE, promotion P7, ISEP Amadou Trawaré, Diamniadio | dash0596-spec |
| Seynabou Seck | TS-DBE, promotion P7, ISEP Amadou Trawaré, Diamniadio | Seynabouseckseynabou06 |

Enseignant responsable : Abdoulaye Mbaye, Département Informatique, ISEP Amadou Trawaré, Diamniadio.

## Répartition du travail (prévue)

| Étudiante | Parties prises en charge |
|---|---|
| Adama Faye | Côté vendeur : comptes et boutiques, catalogue (catégories, produits, offres), stocks, expéditions, relevé vendeur |
| Seynabou Seck | Côté client : panier, commandes et sous-commandes, paiement, remboursement, avis |
| Ensemble | Conception (UML, schéma MySQL), recherche à facettes, interface graphique, impression, performance, rapport |

## Avancement des jalons

| Jalon | Contenu | État |
|---|---|---|
| J1 | Conception : diagramme de classes, modèle MySQL, projet Maven | terminé (tag `J1`) |
| J2 | Cœur métier (comptes, catalogue, stocks, panier, commandes) | en cours (tag `J2` posé sur l'état actuel ; commande et paiement à finir) |
| J3 | Intégrations (recherche, paiement test, commissions, livraison, impression) | à faire |
| J4 | Campagne de charge avant et après optimisation | à faire |
| J5 | Rapport et soutenance | à faire |

## Contenu du dépôt

| Dossier ou fichier | Rôle |
|---|---|
| `pom.xml` | Dépendances, compilation, tests, packaging |
| `src/main/java/sn/isep/` | Code, en packages `modele`, `dao`, `service`, `ui`, `util` |
| `sql/schema.sql` | Création de la base `place_marche` (18 tables) |
| `src/test/java/sn/isep/` | Tests JUnit 5 (33 tests, sur la vraie base MySQL) |
| `src/main/resources/config.properties.example` | Modèle de configuration de la base (sans mot de passe) |
| `docs/` | Diagrammes de cas d'utilisation et de classes (images PNG et sources PlantUML) |

## Prérequis

- JDK 17 ou plus
- Apache Maven 3.x
- MySQL 8
- Git

## Création de la base

Le script est rejouable : il supprime puis recrée les tables.

```
mysql -u root -p -e "source sql/schema.sql"
```

Le script `data.sql` (jeu de données) sera ajouté plus tard.

## Configuration

La connexion à la base est lue dans `src/main/resources/config.properties`. Ce fichier est ignoré par Git (voir `.gitignore`) : chaque membre crée le sien à partir du modèle.

```
copy src\main\resources\config.properties.example src\main\resources\config.properties
```

Puis ouvrir `config.properties` et remplacer `METTRE_ICI_VOTRE_MOT_DE_PASSE` par le mot de passe MySQL local.
Ne jamais envoyer un mot de passe réel sur GitHub : seul le fichier `.example` est versionné.

## Commandes Maven

```
mvn clean compile
mvn test
mvn package
```

Les tests s'exécutent sur la base `place_marche` (créée avec `sql/schema.sql`) : chacun crée ses propres données temporaires puis les supprime, sans toucher aux autres données.

Le lancement de l'application (`mvn exec:java` ou `mvn javafx:run`) sera ajouté avec l'interface graphique.

## Règles métier vérifiées par les tests

| Règle | Contenu | Test |
|---|---|---|
| RG-02 | Une seule offre par boutique, produit et état | `OffreDaoTest` |
| RG-03 | Une sortie ou réservation de stock ne dépasse jamais le stock disponible | `StockServiceTest` |
| RG-07 | Verrou optimiste sur l'offre : une modification concurrente est refusée | `OffreDaoTest` |
| RG-08 | Commission figée sur chaque ligne de commande ; relevé vendeur (brut, commission, net) | `ReleveServiceTest` |
| RG-15 | Mot de passe stocké uniquement sous forme de hachage PBKDF2 | `CompteServiceTest`, `MotDePasseTest` |
| EF-01 | E-mail unique à l'inscription | `CompteServiceTest` |

## Partie vendeur : ce qui est disponible

- Comptes : inscription et connexion (`CompteService`).
- Boutiques : ouverture, validation (le propriétaire devient vendeur), suspension (`BoutiqueService`).
- Catalogue : catégories, produits avec attributs, offres (`CategorieDao`, `ProduitDao`, `OffreDao`).
- Stock : entrée, sortie, réservation, libération, ajustement, avec journal des mouvements (`StockService`).
- Sous-commandes : préparation puis expédition (`SousCommandeService`).
- Relevé vendeur : montants acquis (livrés) et en cours (`ReleveService`).

## Comptes de test

Aucun compte fixe pour l'instant : le script `data.sql` (jeu de données) sera ajouté avant la soutenance. Les tests créent et suppriment leurs propres comptes.
