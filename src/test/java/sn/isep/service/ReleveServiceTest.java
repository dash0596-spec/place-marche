package sn.isep.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sn.isep.Fixture;
import sn.isep.modele.ReleveVendeur;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

class ReleveServiceTest {

    private Fixture f;
    private long clientId;
    private long adresseId;
    private long commandeLivree;
    private long commandePayee;
    private final ReleveService service = new ReleveService();

    @BeforeEach
    void preparer() throws Exception {
        f = Fixture.creer();
        try (Connection cn = Connexion.ouvrir()) {
            clientId = inserer(cn, "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) "
                    + "VALUES ('Client Releve', 'rtest-" + System.nanoTime() + "@exemple.sn', 'x', 'x', 'CLIENT')");
            adresseId = inserer(cn, "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays) "
                    + "VALUES (" + clientId + ", 'Maison', 'Rue 1', 'Dakar', 'Senegal')");
            // 2 x 1000 a 10 % : brut 2000, commission 200
            commandeLivree = commande(cn, "LIVREE", 2);
            // 1 x 1000 a 10 % : brut 1000, commission 100
            commandePayee = commande(cn, "PAYEE", 1);
        }
    }

    private long commande(Connection cn, String statutSous, int quantite) throws Exception {
        long c = inserer(cn, "INSERT INTO commande (client_id, adresse_livraison_id, statut) VALUES ("
                + clientId + ", " + adresseId + ", 'PAYEE')");
        long s = inserer(cn, "INSERT INTO sous_commande (commande_id, boutique_id, statut) VALUES ("
                + c + ", " + f.boutiqueId + ", '" + statutSous + "')");
        inserer(cn, "INSERT INTO ligne_commande (sous_commande_id, offre_id, quantite, prix_unitaire, taux_commission) "
                + "VALUES (" + s + ", " + f.offreId + ", " + quantite + ", 1000.00, 0.1000)");
        return c;
    }

    @AfterEach
    void nettoyer() throws Exception {
        Fixture.executer("DELETE FROM commande WHERE id IN (" + commandeLivree + ", " + commandePayee + ")");
        Fixture.executer("DELETE FROM adresse WHERE id = " + adresseId);
        f.supprimer();
        Fixture.executer("DELETE FROM utilisateur WHERE id = " + clientId);
    }

    private static long inserer(Connection cn, String sql) throws Exception {
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static void egal(String attendu, BigDecimal reel) {
        assertEquals(0, new BigDecimal(attendu).compareTo(reel), "attendu " + attendu + " mais " + reel);
    }

    @Test
    void leReleveSepareLAcquisEtLEnCours() {
        ReleveVendeur r = service.releve(f.boutiqueId);
        egal("2000.00", r.getBrutAcquis());
        egal("200.00", r.getCommissionAcquise());
        egal("1800.00", r.getNetAcquis());
        egal("1000.00", r.getBrutEnCours());
        egal("100.00", r.getCommissionEnCours());
        egal("900.00", r.getNetEnCours());
    }

    @Test
    void uneBoutiqueSansVenteALesMontantsAZero() throws Exception {
        Fixture autre = Fixture.creer();
        try {
            ReleveVendeur r = service.releve(autre.boutiqueId);
            egal("0", r.getNetAcquis());
            egal("0", r.getNetEnCours());
        } finally {
            autre.supprimer();
        }
    }

    @Test
    void uneBoutiqueInconnueEstRefusee() {
        assertThrows(RegleMetierException.class, () -> service.releve(-1));
    }
}
