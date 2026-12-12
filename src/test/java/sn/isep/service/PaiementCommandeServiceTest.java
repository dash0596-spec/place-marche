package sn.isep.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sn.isep.Fixture;
import sn.isep.modele.ArticleDemande;
import sn.isep.modele.ResultatPaiement;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

class PaiementCommandeServiceTest {

    private static final String BONNE_CARTE = "4111111111111111";
    private static final String CARTE_REFUSEE = "4000000000000002";

    private Fixture f;
    private long clientId;
    private long adresseId;
    private long commandeId;
    private final PaiementCommandeService service = new PaiementCommandeService(new PasserelleSimulee());

    @BeforeEach
    void preparer() throws Exception {
        f = Fixture.creer();
        Fixture.executer("UPDATE boutique SET statut = 'VALIDEE' WHERE id = " + f.boutiqueId);
        try (Connection cn = Connexion.ouvrir()) {
            clientId = inserer(cn, "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) "
                    + "VALUES ('Client Pay', 'paytest-" + System.nanoTime() + "@exemple.sn', 'x', 'x', 'CLIENT')");
            adresseId = inserer(cn, "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays) "
                    + "VALUES (" + clientId + ", 'Maison', 'Rue 1', 'Dakar', 'Senegal')");
        }
        // 3 articles a 1000 : total 3000, stock reserve 3
        commandeId = new PassageCommandeService().passer(clientId, adresseId, List.of(new ArticleDemande(f.offreId, 3)));
    }

    @AfterEach
    void nettoyer() throws Exception {
        Fixture.executer("DELETE FROM paiement WHERE commande_id = " + commandeId);
        Fixture.executer("DELETE FROM commande WHERE client_id = " + clientId);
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

    private String texte(String sql) throws Exception {
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    private int nombre(String sql) throws Exception {
        return Integer.parseInt(texte(sql));
    }

    @Test
    void unPaiementReussiPayeLaCommandeEtSortLeStock() throws Exception {
        ResultatPaiement r = service.payer(commandeId, "TX-" + commandeId + "-A", BONNE_CARTE);
        assertTrue(r.isReussi());
        assertEquals("PAYEE", texte("SELECT statut FROM commande WHERE id = " + commandeId));
        assertEquals("PAYEE", texte("SELECT statut FROM sous_commande WHERE commande_id = " + commandeId));
        assertEquals("REUSSI", texte("SELECT statut FROM paiement WHERE commande_id = " + commandeId));
        assertEquals(7, nombre("SELECT stock_physique FROM offre WHERE id = " + f.offreId));
        assertEquals(0, nombre("SELECT stock_reserve FROM offre WHERE id = " + f.offreId));
    }

    @Test
    void lePaiementEnregistreLeBonMontant() throws Exception {
        service.payer(commandeId, "TX-" + commandeId + "-M", BONNE_CARTE);
        assertEquals(3000, nombre("SELECT CAST(montant AS SIGNED) FROM paiement WHERE commande_id = " + commandeId));
    }

    @Test
    void uneCarteRefuseeLaisseLaCommandePayableEtLeStockReserve() throws Exception {
        ResultatPaiement r = service.payer(commandeId, "TX-" + commandeId + "-R", CARTE_REFUSEE);
        assertFalse(r.isReussi());
        assertEquals("EN_ATTENTE_PAIEMENT", texte("SELECT statut FROM commande WHERE id = " + commandeId));
        assertEquals("ECHEC", texte("SELECT statut FROM paiement WHERE commande_id = " + commandeId));
        assertEquals(3, nombre("SELECT stock_reserve FROM offre WHERE id = " + f.offreId));
        // Nouvelle tentative avec un nouvel identifiant : possible.
        assertTrue(service.payer(commandeId, "TX-" + commandeId + "-R2", BONNE_CARTE).isReussi());
    }

    @Test
    void rg10_laMemeTransactionNeDebitePasDeuxFois() throws Exception {
        String tx = "TX-" + commandeId + "-I";
        assertTrue(service.payer(commandeId, tx, BONNE_CARTE).isReussi());
        assertTrue(service.payer(commandeId, tx, BONNE_CARTE).isReussi());
        assertEquals(1, nombre("SELECT COUNT(*) FROM paiement WHERE commande_id = " + commandeId));
        assertEquals(7, nombre("SELECT stock_physique FROM offre WHERE id = " + f.offreId));
    }

    @Test
    void uneCommandeDejaPayeeNePeutPasEtrePayeeAvecUneAutreTransaction() {
        service.payer(commandeId, "TX-" + commandeId + "-P1", BONNE_CARTE);
        assertThrows(RegleMetierException.class,
                () -> service.payer(commandeId, "TX-" + commandeId + "-P2", BONNE_CARTE));
    }

    @Test
    void uneCommandeInconnueOuUnIdentifiantVideSontRefuses() {
        assertThrows(RegleMetierException.class, () -> service.payer(-1, "TX-X", BONNE_CARTE));
        assertThrows(RegleMetierException.class, () -> service.payer(commandeId, " ", BONNE_CARTE));
    }
}
