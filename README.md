# Place de marché multi-vendeurs

Projet en binôme 2026-2027 : place de marché multi-vendeurs avec paiement en ligne (mode test).
Java 17 (JDK), JDBC, MySQL 8, Maven, JUnit 5.

Rapport complet : [`docs/Rapport_J5_place_de_marche.pdf`](docs/Rapport_J5_place_de_marche.pdf).

## Équipe

| Étudiante | Formation | Compte GitHub |
|---|---|---|
| Adama Faye | TS-DBE, promotion P7, ISEP Amadou Trawaré, Diamniadio | dash0596-spec |
| Seynabou Seck | TS-DBE, promotion P7, ISEP Amadou Trawaré, Diamniadio | Seynabouseckseynabou06 |

Enseignant responsable : Abdoulaye Mbaye, Département Informatique, ISEP Amadou Trawaré, Diamniadio.

## Répartition du travail

| Étudiante | Parties réalisées |
|---|---|
| Adama Faye | Conception (diagrammes, schéma MySQL), comptes, boutiques, catalogue (catégories, produits, offres), stock, sous-commandes, relevé vendeur, passage de commande, paiement simulé, transporteur simulé et suivi de livraison, tests JUnit, mesures de performance, démonstration, rapport |
| Seynabou Seck | Côté client : panier (`Panier`, `LignePanier`, `PanierDao`, `PanierService`), statuts de commande et de paiement, entrée « commande depuis le panier » (`Commande`, `CommandeDao`, `CommandeService`) |

Non réalisés : interface graphique (Swing ou JavaFX), recherche à facettes en tant que fonctionnalité (la requête est mesurée au jalon J4), remboursement, avis, impression.

## Avancement des jalons

| Jalon | Contenu | État |
|---|---|---|
| J1 | Conception : diagrammes, modèle MySQL, projet Maven | terminé (tag `J1`) |
| J2 | Cœur métier : comptes, boutiques, catalogue, stock, sous-commandes, relevé, panier | terminé (tag `J2`) |
| J3 | Intégrations : passage de commande, paiement et transporteur simulés, suivi de livraison, commissions | terminé (tag `J3`) |
| J4 | Performance : mesures avant et après index | terminé (tag `J4`) |
| J5 | Rapport | terminé (tag `J5`) |

Le panier est relié au passage de commande : `CommandeService` lit le panier du client puis confie la création à `PassageCommandeService`, le moteur unique de commande ; le panier est vidé dans la même transaction (trois tests dans `PassageCommandeServiceTest`).

## Contenu du dépôt

| Dossier ou fichier | Rôle |
|---|---|
| `pom.xml` | Dépendances, compilation, tests, packaging |
| `src/main/java/sn/isep/` | Code, en packages `modele`, `dao`, `service`, `util` |
| `src/main/java/sn/isep/util/Demo.java` | Démonstration en ligne de commande du parcours complet d'une commande |
| `src/main/java/sn/isep/util/BenchPerformance.java` | Outil de mesure de performance (jalon J4) |
| `src/test/java/sn/isep/` | Tests JUnit 5 (55 tests, sur la vraie base MySQL) |
| `sql/schema.sql` | Création de la base `place_marche` (18 tables, sans index d'optimisation) |
| `sql/index.sql`, `sql/index_drop.sql` | Index d'optimisation du jalon J4, et leur retrait |
| `src/main/resources/config.properties.example` | Modèle de configuration de la base (sans mot de passe) |
| `docs/` | Rapport (PDF), diagrammes (PNG et sources PlantUML), mesures de performance (`performance_avant.md`, `performance_apres.md`) |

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

Les 55 tests s'exécutent sur la base `place_marche` (créée avec `sql/schema.sql`) : chacun crée ses propres données temporaires puis les supprime, sans toucher aux autres données.

## Démonstration

La classe `Demo` déroule en 10 étapes le parcours d'une commande : stock réservé, commande trop grande refusée, paiement refusé puis accepté, même paiement rejoué sans double débit, préparation, expédition, suivi de livraison, relevé du vendeur et transition interdite.

```
mvn -q org.codehaus.mojo:exec-maven-plugin:3.1.0:java "-Dexec.mainClass=sn.isep.util.Demo"
```

La démonstration crée ses propres données à chaque lancement et les laisse dans la base. Il n'y a pas de comptes de test fixes ni de fichier `data.sql`.

## Règles métier vérifiées par les tests

| Règle | Contenu | Test |
|---|---|---|
| RG-02 | Une seule offre par boutique, produit et état | `OffreDaoTest` |
| RG-03 | Une sortie ou réservation de stock ne dépasse jamais le stock disponible | `StockServiceTest`, `PassageCommandeServiceTest` |
| RG-07 | Verrou optimiste sur l'offre : une modification concurrente est refusée | `OffreDaoTest` |
| RG-08 | Commission : taux de la boutique, sinon de la catégorie, sinon 10 %, figé sur chaque ligne de commande ; relevé vendeur (brut, commission, net) | `PassageCommandeServiceTest`, `ReleveServiceTest` |
| RG-10 | Un même identifiant de transaction ne débite jamais deux fois | `PaiementCommandeServiceTest` |
| RG-15 | Mot de passe stocké uniquement sous forme de hachage PBKDF2 | `CompteServiceTest`, `MotDePasseTest` |
| EF-01 | E-mail unique à l'inscription | `CompteServiceTest` |

## Fonctionnalités disponibles

- Comptes : inscription et connexion (`CompteService`).
- Boutiques : ouverture, validation (le propriétaire devient vendeur), suspension (`BoutiqueService`).
- Catalogue : catégories, produits, offres (`CategorieDao`, `ProduitDao`, `OffreDao`).
- Stock : entrée, sortie, réservation, libération, ajustement, avec journal des mouvements (`StockService`).
- Commande : passage de commande en une transaction, avec réservation du stock et une sous-commande par boutique (`PassageCommandeService`), depuis le panier via `CommandeService`.
- Paiement : derrière l'interface `PasserellePaiement`, avec une passerelle simulée (`PaiementCommandeService`).
- Livraison : derrière l'interface `Transporteur`, avec un transporteur simulé et un suivi par étapes (`SuiviLivraisonService`).
- Sous-commandes : préparation puis expédition (`SousCommandeService`).
- Relevé vendeur : montants acquis (livrés) et en cours (`ReleveService`).

## Performance (jalon J4)

Quatre index rendent quatre des cinq requêtes mesurées de 6 à 26 fois plus rapides ; la requête à facettes ne progresse pas. Le détail est dans `docs/performance_avant.md`, `docs/performance_apres.md` et le rapport.

Pour refaire la campagne (depuis la racine du projet, MySQL démarré), remplacer `<mode>` dans la commande ci-dessous :

```
mvn -q org.codehaus.mojo:exec-maven-plugin:3.1.0:java "-Dexec.mainClass=sn.isep.util.BenchPerformance" "-Dexec.args=<mode>"
```

| Mode | Effet |
|---|---|
| `generer` | Crée le jeu de test (50 000 produits, 100 000 offres, 60 000 commandes, 100 000 mouvements), préfixé `PERF` |
| `mesurer avant` ou `mesurer apres` | Mesure 5 requêtes et écrit `docs/performance_<étiquette>.md` |
| `indexer` | Exécute `sql/index.sql` |
| `desindexer` | Exécute `sql/index_drop.sql` |
| `nettoyer` | Supprime le jeu de test `PERF` |
