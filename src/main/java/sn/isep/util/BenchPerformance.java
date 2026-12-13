package sn.isep.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Jalon J4 : campagne de mesure. Modes (a lancer depuis la racine du projet) :
 *   generer            cree un gros jeu de donnees de test (prefixe PERF)
 *   mesurer <etiquette> mesure 5 requetes, ecrit docs/performance_<etiquette>.md
 *   indexer            execute sql/index.sql
 *   desindexer         execute sql/index_drop.sql
 *   nettoyer           supprime toutes les donnees PERF
 */
public class BenchPerformance {

    private static final int NB_VENDEURS = 100;
    private static final int NB_CATEGORIES = 20;
    private static final int NB_PRODUITS = 50_000;
    private static final int NB_COMMANDES = 60_000;
    private static final int NB_MOUVEMENTS = 100_000;
    private static final int LOT = 2_000;

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("Modes : generer | mesurer <etiquette> | indexer | desindexer | nettoyer");
            return;
        }
        switch (args[0]) {
            case "generer" -> generer();
            case "mesurer" -> mesurer(args.length > 1 ? args[1] : "mesure");
            case "indexer" -> executerFichier("sql/index.sql");
            case "desindexer" -> executerFichier("sql/index_drop.sql");
            case "nettoyer" -> nettoyer();
            default -> System.out.println("Mode inconnu : " + args[0]);
        }
    }

    // ------------------------------------------------------------------ generation

    private static void generer() throws Exception {
        try (Connection cn = Connexion.ouvrir()) {
            if (compter(cn, "SELECT COUNT(*) FROM categorie WHERE nom LIKE 'PERF-%'") > 0) {
                System.out.println("Des donnees PERF existent deja. Lancez d'abord : nettoyer");
                return;
            }
            cn.setAutoCommit(false);
            Random r = new Random(42);
            long debut = System.currentTimeMillis();

            // Utilisateurs : 1 client + vendeurs
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) VALUES (?, ?, 'x', 'x', ?)")) {
                ps.setString(1, "Perf Client"); ps.setString(2, "perf-client@perf.sn"); ps.setString(3, "CLIENT");
                ps.addBatch();
                for (int i = 0; i < NB_VENDEURS; i++) {
                    ps.setString(1, "Perf Vendeur " + i); ps.setString(2, "perf-v" + i + "@perf.sn"); ps.setString(3, "VENDEUR");
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            cn.commit();
            long clientId = ids(cn, "SELECT id FROM utilisateur WHERE email = 'perf-client@perf.sn'")[0];
            long[] vendeurs = ids(cn, "SELECT id FROM utilisateur WHERE email LIKE 'perf-v%@perf.sn' ORDER BY id");

            long adresseId;
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays) VALUES (?, 'Perf', 'Rue 1', 'Dakar', 'Senegal')",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, clientId);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { rs.next(); adresseId = rs.getLong(1); }
            }

            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO boutique (proprietaire_id, nom, coordonnees_reversement, statut) VALUES (?, ?, 'x', 'VALIDEE')")) {
                for (int i = 0; i < vendeurs.length; i++) {
                    ps.setLong(1, vendeurs[i]); ps.setString(2, "PERF-B" + i); ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = cn.prepareStatement("INSERT INTO categorie (nom) VALUES (?)")) {
                for (int i = 0; i < NB_CATEGORIES; i++) { ps.setString(1, "PERF-C" + i); ps.addBatch(); }
                ps.executeBatch();
            }
            cn.commit();
            long[] boutiques = ids(cn, "SELECT id FROM boutique WHERE nom LIKE 'PERF-B%' ORDER BY id");
            long[] categories = ids(cn, "SELECT id FROM categorie WHERE nom LIKE 'PERF-C%' ORDER BY id");

            try (PreparedStatement ps = cn.prepareStatement("INSERT INTO produit (categorie_id, nom) VALUES (?, ?)")) {
                for (int i = 0; i < NB_PRODUITS; i++) {
                    ps.setLong(1, categories[i % categories.length]);
                    ps.setString(2, String.format("PERF-%06d", i));
                    ps.addBatch();
                    if ((i + 1) % LOT == 0) { ps.executeBatch(); cn.commit(); }
                }
                ps.executeBatch(); cn.commit();
            }
            System.out.println("Produits : " + NB_PRODUITS);
            long[] produits = ids(cn, "SELECT id FROM produit WHERE nom LIKE 'PERF-%' ORDER BY id");

            // Offres : chaque produit en NEUF puis en OCCASION chez une boutique (respecte l'unicite RG-02)
            int nbOffres = 0;
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO offre (boutique_id, produit_id, prix, stock_physique, stock_reserve, seuil_alerte, etat, active) "
                  + "VALUES (?, ?, ?, 100, 0, 5, ?, ?)")) {
                for (String etat : new String[] {"NEUF", "OCCASION"}) {
                    for (int i = 0; i < produits.length; i++) {
                        ps.setLong(1, boutiques[i % boutiques.length]);
                        ps.setLong(2, produits[i]);
                        ps.setBigDecimal(3, java.math.BigDecimal.valueOf(1000L + 500L * r.nextInt(400)));
                        ps.setString(4, etat);
                        ps.setBoolean(5, r.nextInt(10) != 0);
                        ps.addBatch();
                        nbOffres++;
                        if (nbOffres % LOT == 0) { ps.executeBatch(); cn.commit(); }
                    }
                }
                ps.executeBatch(); cn.commit();
            }
            System.out.println("Offres : " + nbOffres);
            long[] offres = ids(cn, "SELECT o.id FROM offre o JOIN boutique b ON b.id = o.boutique_id WHERE b.nom LIKE 'PERF-B%'");

            String[] statuts = {"EN_ATTENTE_PAIEMENT", "PAYEE", "PAYEE", "PAYEE", "EXPIREE", "ANNULEE", "LIVREE", "LIVREE"};
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO commande (client_id, adresse_livraison_id, date_creation, statut) VALUES (?, ?, ?, ?)")) {
                for (int i = 0; i < NB_COMMANDES; i++) {
                    ps.setLong(1, clientId); ps.setLong(2, adresseId);
                    ps.setTimestamp(3, dateAleatoire(r));
                    ps.setString(4, statuts[r.nextInt(statuts.length)]);
                    ps.addBatch();
                    if ((i + 1) % LOT == 0) { ps.executeBatch(); cn.commit(); }
                }
                ps.executeBatch(); cn.commit();
            }
            System.out.println("Commandes : " + NB_COMMANDES);

            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO mouvement_stock (offre_id, type, quantite, date_mouvement, motif) VALUES (?, 'ENTREE', 5, ?, 'perf')")) {
                for (int i = 0; i < NB_MOUVEMENTS; i++) {
                    ps.setLong(1, offres[r.nextInt(offres.length)]);
                    ps.setTimestamp(2, dateAleatoire(r));
                    ps.addBatch();
                    if ((i + 1) % LOT == 0) { ps.executeBatch(); cn.commit(); }
                }
                ps.executeBatch(); cn.commit();
            }
            System.out.println("Mouvements : " + NB_MOUVEMENTS);
            System.out.println("Generation terminee en " + (System.currentTimeMillis() - debut) / 1000 + " s.");
        }
    }

    private static Timestamp dateAleatoire(Random r) {
        return Timestamp.from(Instant.now().minus(r.nextInt(365 * 24), ChronoUnit.HOURS));
    }

    // ------------------------------------------------------------------ mesure

    private static void mesurer(String etiquette) throws Exception {
        try (Connection cn = Connexion.ouvrir()) {
            long cat = ids(cn, "SELECT id FROM categorie WHERE nom = 'PERF-C3'")[0];
            String[][] requetes = {
                {"Catalogue par fourchette de prix (etat, active, prix)",
                 "SELECT o.id, o.prix FROM offre o WHERE o.etat = 'NEUF' AND o.active = 1 "
               + "AND o.prix BETWEEN 50000 AND 50500 ORDER BY o.prix LIMIT 20"},
                {"Recherche de produit par prefixe de nom",
                 "SELECT id, nom FROM produit WHERE nom LIKE 'PERF-0421%'"},
                {"Recherche a facettes : categorie + prix",
                 "SELECT o.id, o.prix FROM offre o JOIN produit p ON p.id = o.produit_id "
               + "WHERE p.categorie_id = " + cat + " AND o.etat = 'NEUF' AND o.active = 1 "
               + "AND o.prix BETWEEN 20000 AND 60000 ORDER BY o.prix LIMIT 20"},
                {"Tableau de bord : commandes payees sur 7 jours",
                 "SELECT COUNT(*) FROM commande WHERE statut = 'PAYEE' AND date_creation >= NOW() - INTERVAL 7 DAY"},
                {"Journal de stock sur une periode de 3 jours",
                 "SELECT COUNT(*), SUM(quantite) FROM mouvement_stock "
               + "WHERE date_mouvement BETWEEN NOW() - INTERVAL 10 DAY AND NOW() - INTERVAL 7 DAY"}
            };

            StringBuilder md = new StringBuilder();
            md.append("# Mesures de performance : ").append(etiquette).append("\n\n");
            md.append("Donnees de test : ").append(compter(cn, "SELECT COUNT(*) FROM produit")).append(" produits, ")
              .append(compter(cn, "SELECT COUNT(*) FROM offre")).append(" offres, ")
              .append(compter(cn, "SELECT COUNT(*) FROM commande")).append(" commandes, ")
              .append(compter(cn, "SELECT COUNT(*) FROM mouvement_stock")).append(" mouvements de stock.\n\n");
            md.append("Mediane de 5 executions (apres 1 execution de rechauffement).\n\n");
            md.append("| Requete | Mediane (ms) | Plan : table / index / lignes examinees |\n|---|---|---|\n");

            for (String[] q : requetes) {
                executerEtLire(cn, q[1]); // rechauffement
                long[] t = new long[5];
                for (int i = 0; i < t.length; i++) {
                    long d = System.nanoTime();
                    executerEtLire(cn, q[1]);
                    t[i] = (System.nanoTime() - d) / 1000;   // microsecondes
                }
                Arrays.sort(t);
                double ms = t[2] / 1000.0;
                String plan = plan(cn, q[1]);
                String ligne = "| " + q[0] + " | " + String.format("%.2f", ms) + " | " + plan + " |";
                md.append(ligne).append("\n");
                System.out.println(ligne);
            }
            Files.createDirectories(Path.of("docs"));
            Path sortie = Path.of("docs", "performance_" + etiquette + ".md");
            Files.writeString(sortie, md.toString());
            System.out.println("\nResultats ecrits dans " + sortie);
        }
    }

    private static void executerEtLire(Connection cn, String sql) throws SQLException {
        try (Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) { /* on lit tout pour mesurer le cout reel */ }
        }
    }

    private static String plan(Connection cn, String sql) throws SQLException {
        List<String> morceaux = new ArrayList<>();
        try (Statement st = cn.createStatement(); ResultSet rs = st.executeQuery("EXPLAIN " + sql)) {
            while (rs.next()) {
                String cle = rs.getString("key");
                morceaux.add(rs.getString("table") + " / " + (cle == null ? "AUCUN (parcours complet)" : cle)
                        + " / " + rs.getString("rows"));
            }
        }
        return String.join(" ; ", morceaux);
    }

    // ------------------------------------------------------------------ index et nettoyage

    private static void executerFichier(String chemin) throws Exception {
        String contenu = Files.readString(Path.of(chemin));
        StringBuilder sansCommentaires = new StringBuilder();
        for (String ligne : contenu.split("\n")) {
            if (!ligne.trim().startsWith("--")) sansCommentaires.append(ligne).append("\n");
        }
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            for (String instruction : sansCommentaires.toString().split(";")) {
                if (instruction.isBlank()) continue;
                long d = System.currentTimeMillis();
                st.execute(instruction.trim());
                System.out.println("OK (" + (System.currentTimeMillis() - d) + " ms) : " + instruction.trim());
            }
        }
    }

    private static void nettoyer() throws Exception {
        String[] sql = {
            "DELETE FROM commande WHERE client_id IN (SELECT id FROM utilisateur WHERE email LIKE 'perf-%@perf.sn')",
            "DELETE FROM offre WHERE boutique_id IN (SELECT id FROM boutique WHERE nom LIKE 'PERF-B%')",
            "DELETE FROM produit WHERE nom LIKE 'PERF-%'",
            "DELETE FROM categorie WHERE nom LIKE 'PERF-C%'",
            "DELETE FROM boutique WHERE nom LIKE 'PERF-B%'",
            "DELETE FROM adresse WHERE utilisateur_id IN (SELECT id FROM utilisateur WHERE email LIKE 'perf-%@perf.sn')",
            "DELETE FROM utilisateur WHERE email LIKE 'perf-%@perf.sn'"
        };
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            for (String s : sql) {
                int n = st.executeUpdate(s);
                System.out.println(n + " lignes : " + s);
            }
        }
    }

    // ------------------------------------------------------------------ utilitaires

    private static long compter(Connection cn, String sql) throws SQLException {
        try (Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static long[] ids(Connection cn, String sql) throws SQLException {
        List<Long> liste = new ArrayList<>();
        try (Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) liste.add(rs.getLong(1));
        }
        long[] t = new long[liste.size()];
        for (int i = 0; i < t.length; i++) t[i] = liste.get(i);
        return t;
    }
}
