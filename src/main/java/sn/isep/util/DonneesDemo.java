package sn.isep.util;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import sn.isep.service.CompteService;

/**
 * Remplit la base avec un petit catalogue de démonstration (deux boutiques validées, un client avec adresse).
 * Lancement : mvn -q org.codehaus.mojo:exec-maven-plugin:3.1.0:java "-Dexec.mainClass=sn.isep.util.DonneesDemo"
 * Sans danger si on le relance : il ne fait rien quand les données existent déjà.
 */
public class DonneesDemo {

    static final String MOT_DE_PASSE = "MotDePasse1";
    static final String EMAIL_CLIENT = "client.demo@exemple.sn";

    public static void main(String[] args) throws Exception {
        try (Connection cn = Connexion.ouvrir()) {
            if (existe(cn, "SELECT 1 FROM boutique WHERE nom = 'Boutique Demo Dakar'")) {
                System.out.println("Les données de démonstration existent déjà : rien à faire.");
                afficherComptes();
                return;
            }
        }
        CompteService comptes = new CompteService();
        long vendeur1 = compte(comptes, "Vendeur Demo Dakar", "vendeur.dakar@exemple.sn");
        long vendeur2 = compte(comptes, "Vendeur Demo Thies", "vendeur.thies@exemple.sn");
        long client = compte(comptes, "Client Demo", EMAIL_CLIENT);

        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                executer(cn, "UPDATE utilisateur SET role = 'VENDEUR' WHERE id IN (" + vendeur1 + ", " + vendeur2 + ")");
                if (!existe(cn, "SELECT 1 FROM adresse WHERE utilisateur_id = " + client)) {
                    executer(cn, "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays) VALUES ("
                            + client + ", 'Maison', 'Rue 10 Diamniadio', 'Diamniadio', 'Senegal')");
                }
                long b1 = boutique(cn, vendeur1, "Boutique Demo Dakar");
                long b2 = boutique(cn, vendeur2, "Boutique Demo Thies");
                long electro = categorie(cn, "Electronique (demo)", "0.0800");
                long maison = categorie(cn, "Maison (demo)", null);
                long papeterie = categorie(cn, "Papeterie (demo)", null);

                long casque = produit(cn, electro, "Casque audio Bluetooth", "Sonora");
                long chargeur = produit(cn, electro, "Chargeur rapide 30W", "Voltix");
                long clavier = produit(cn, electro, "Clavier sans fil", "Keyra");
                long souris = produit(cn, electro, "Souris ergonomique", "Keyra");
                long bouteille = produit(cn, maison, "Bouteille isotherme 1L", "Thermo");
                long lampe = produit(cn, maison, "Lampe de bureau LED", "Lumia");
                long cahier = produit(cn, papeterie, "Cahier A4 200 pages", "Papyrus");
                long stylos = produit(cn, papeterie, "Lot de 10 stylos", "Papyrus");

                offre(cn, b1, casque, "25000", 12, "NEUF");
                offre(cn, b2, casque, "22000", 5, "OCCASION");
                offre(cn, b1, chargeur, "8500", 30, "NEUF");
                offre(cn, b2, chargeur, "9000", 20, "NEUF");
                offre(cn, b1, clavier, "12000", 15, "NEUF");
                offre(cn, b2, souris, "7500", 25, "NEUF");
                offre(cn, b2, bouteille, "6500", 40, "NEUF");
                offre(cn, b1, lampe, "10500", 10, "NEUF");
                offre(cn, b1, cahier, "1500", 100, "NEUF");
                offre(cn, b2, cahier, "1400", 80, "NEUF");
                offre(cn, b2, stylos, "2000", 60, "NEUF");
                cn.commit();
            } catch (SQLException | RuntimeException e) {
                cn.rollback();
                throw e;
            }
        }
        System.out.println("Données de démonstration créées : 2 boutiques, 8 produits, 11 offres.");
        afficherComptes();
    }

    private static void afficherComptes() {
        System.out.println("Compte client de démonstration : " + EMAIL_CLIENT + " / " + MOT_DE_PASSE);
        System.out.println("Comptes vendeurs : vendeur.dakar@exemple.sn et vendeur.thies@exemple.sn / " + MOT_DE_PASSE);
    }

    /** Crée le compte, ou retrouve son id s'il existe déjà. */
    private static long compte(CompteService comptes, String nom, String email) throws SQLException {
        try (Connection cn = Connexion.ouvrir()) {
            Long id = trouverId(cn, "SELECT id FROM utilisateur WHERE email = '" + email + "'");
            if (id != null) {
                return id;
            }
        }
        return comptes.inscrire(nom, email, MOT_DE_PASSE, null).getId();
    }

    private static long boutique(Connection cn, long proprietaire, String nom) throws SQLException {
        return inserer(cn, "INSERT INTO boutique (proprietaire_id, nom, description, coordonnees_reversement, statut) "
                + "VALUES (" + proprietaire + ", '" + nom + "', 'Boutique de demonstration', 'WAVE 770000000', 'VALIDEE')");
    }

    private static long categorie(Connection cn, String nom, String taux) throws SQLException {
        return inserer(cn, "INSERT INTO categorie (nom, taux_commission) VALUES ('" + nom + "', "
                + (taux == null ? "NULL" : taux) + ")");
    }

    private static long produit(Connection cn, long categorie, String nom, String marque) throws SQLException {
        return inserer(cn, "INSERT INTO produit (categorie_id, nom, marque) VALUES (" + categorie + ", '"
                + nom + "', '" + marque + "')");
    }

    private static void offre(Connection cn, long boutique, long produit, String prix, int stock, String etat)
            throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("INSERT INTO offre (boutique_id, produit_id, prix, "
                + "stock_physique, seuil_alerte, etat) VALUES (?, ?, ?, ?, 3, ?)")) {
            ps.setLong(1, boutique);
            ps.setLong(2, produit);
            ps.setBigDecimal(3, new BigDecimal(prix));
            ps.setInt(4, stock);
            ps.setString(5, etat);
            ps.executeUpdate();
        }
    }

    private static boolean existe(Connection cn, String sql) throws SQLException {
        try (Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next();
        }
    }

    private static Long trouverId(Connection cn, String sql) throws SQLException {
        try (Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : null;
        }
    }

    private static void executer(Connection cn, String sql) throws SQLException {
        try (Statement st = cn.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    private static long inserer(Connection cn, String sql) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
