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
| J1 | Conception : diagramme de classes, modèle MySQL, projet Maven | en cours |
| J2 | Cœur métier (comptes, catalogue, stocks, panier, commandes) | à faire |
| J3 | Intégrations (recherche, paiement test, commissions, livraison, impression) | à faire |
| J4 | Campagne de charge avant et après optimisation | à faire |
| J5 | Rapport et soutenance | à faire |

## Contenu du dépôt

| Dossier ou fichier | Rôle |
|---|---|
| `pom.xml` | Dépendances, compilation, tests, packaging |
| `src/main/java/sn/isep/` | Code, en packages `modele`, `dao`, `service`, `ui`, `util` |
| `sql/schema.sql` | Création de la base `place_marche` (18 tables) |
| `docs/` | Diagramme de classes (image et source PlantUML) |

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

La connexion à la base sera lue dans un fichier `config.properties` (à compléter au jalon J2).
Ne jamais envoyer un mot de passe réel sur GitHub.

## Commandes Maven

```
mvn clean compile
mvn test
mvn package
```

Le lancement de l'application (`mvn exec:java` ou `mvn javafx:run`) sera ajouté avec l'interface graphique.

## Comptes de test

À compléter avec le jeu de données.
