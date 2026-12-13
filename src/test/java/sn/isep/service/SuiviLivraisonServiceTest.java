package sn.isep.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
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
import sn.isep.modele.EtapeSuivi;
import sn.isep.modele.ReleveVendeur;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/** Test de bout en bout : commande, paiement, preparation, expedition, livraison, releve. */
class SuiviLivraisonServiceTest {

    private Fixture f;
    private long clientId;
    private long adresseId;
    private long commandeId;
    private long sousId;
    private final SuiviLivraisonService suivi = new SuiviLivraisonService(new TransporteurSimule());
    private final SousCommandeService sousCommandes = new SousCommandeService();

    @BeforeEach
    void preparer() throws Exception {
        f = Fixture.creer();
        Fixture.executer("UPDATE boutique SET statut = 'VALIDEE' WHERE id = " + f.boutiqueId);
        try (Connection cn = Connexion.ouvrir()) {
            clientId = inserer(cn, "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) "
                    + "VALUES ('Client Liv', 'livtest-" + System.nanoTime() + "@exemple.sn', 'x', 'x', 'CLIENT')");
            adresseId = inserer(cn, "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays) "
                    + "VALUES (" + clientId + ", 'Maison', 'Rue 1', 'Dakar', 'Senegal')");
        }
        commandeId = new PassageCommandeService().passer(clientId, adresseId, List.of(new ArticleDemande(f.offreId, 3)));
        new PaiementCommandeService(new PasserelleSimulee()).payer(commandeId, "TX-LIV-" + commandeId, "4111111111111111");
        sousId = Long.parseLong(texte("SELECT id FROM sous_commande WHERE commande_id = " + commandeId));
    }

    @AfterEach
    void nettoyer() throws Exception {
        Fixture.executer("DELETE FROM expedition WHERE sous_commande_id = " + sousId);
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

    private static void egal(String attendu, BigDecimal reel) {
        assertEquals(0, new BigDecimal(attendu).compareTo(reel), "attendu " + attendu + " mais " + reel);
    }

    @Test
    void leParcoursCompletMeneLaCommandeAuReleve() throws Exception {
        sousCommandes.preparer(sousId);
        String numero = suivi.expedier(sousId);
        assertNotNull(numero);
        assertEquals("EXPEDIEE", texte("SELECT statut FROM sous_commande WHERE id = " + sousId));

        suivi.enregistrer(sousId, EtapeSuivi.EN_TRANSIT);
        suivi.enregistrer(sousId, EtapeSuivi.LIVREE);

        assertEquals("LIVREE", texte("SELECT statut FROM sous_commande WHERE id = " + sousId));
        assertEquals("LIVREE", texte("SELECT statut FROM commande WHERE id = " + commandeId));
        assertEquals(3, Integer.parseInt(texte("SELECT COUNT(*) FROM evenement_suivi e JOIN expedition x "
                + "ON x.id = e.expedition_id WHERE x.sous_commande_id = " + sousId)));

        ReleveVendeur r = new ReleveService().releve(f.boutiqueId);
        egal("3000.00", r.getBrutAcquis());
        egal("300.00", r.getCommissionAcquise());
        egal("2700.00", r.getNetAcquis());
        egal("0", r.getNetEnCours());
    }

    @Test
    void onNePeutPasExpedierSansPreparer() {
        assertThrows(RegleMetierException.class, () -> suivi.expedier(sousId));
    }

    @Test
    void onNePeutPasSauterUneEtape() {
        sousCommandes.preparer(sousId);
        suivi.expedier(sousId);
        assertThrows(RegleMetierException.class, () -> suivi.enregistrer(sousId, EtapeSuivi.LIVREE));
    }

    @Test
    void unEchecDeLivraisonPeutEtreRelance() throws Exception {
        sousCommandes.preparer(sousId);
        suivi.expedier(sousId);
        suivi.enregistrer(sousId, EtapeSuivi.EN_TRANSIT);
        suivi.enregistrer(sousId, EtapeSuivi.ECHEC);
        assertEquals("EXPEDIEE", texte("SELECT statut FROM sous_commande WHERE id = " + sousId));
        suivi.enregistrer(sousId, EtapeSuivi.EN_TRANSIT);
        suivi.enregistrer(sousId, EtapeSuivi.LIVREE);
        assertEquals("LIVREE", texte("SELECT statut FROM commande WHERE id = " + commandeId));
    }

    @Test
    void apresLaLivraisonPlusAucunEvenementNEstAccepte() {
        sousCommandes.preparer(sousId);
        suivi.expedier(sousId);
        suivi.enregistrer(sousId, EtapeSuivi.EN_TRANSIT);
        suivi.enregistrer(sousId, EtapeSuivi.LIVREE);
        assertThrows(RegleMetierException.class, () -> suivi.enregistrer(sousId, EtapeSuivi.ECHEC));
    }

    @Test
    void sansExpeditionAucunEvenementNEstAccepte() {
        assertThrows(RegleMetierException.class, () -> suivi.enregistrer(sousId, EtapeSuivi.EN_TRANSIT));
    }
}
