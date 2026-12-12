package sn.isep.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sn.isep.Fixture;
import sn.isep.dao.SousCommandeDao;
import sn.isep.modele.SousCommande;
import sn.isep.modele.StatutSousCommande;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

class SousCommandeServiceTest {

    private Fixture f;
    private long clientId;
    private long adresseId;
    private long commandeId;
    private long sousId;
    private final SousCommandeService service = new SousCommandeService();
    private final SousCommandeDao dao = new SousCommandeDao();

    @BeforeEach
    void preparer() throws Exception {
        f = Fixture.creer();
        try (Connection cn = Connexion.ouvrir()) {
            clientId = inserer(cn, "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) "
                    + "VALUES ('Client Test', 'sctest-" + System.nanoTime() + "@exemple.sn', 'x', 'x', 'CLIENT')");
            adresseId = inserer(cn, "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays) "
                    + "VALUES (" + clientId + ", 'Maison', 'Rue 1', 'Dakar', 'Senegal')");
            commandeId = inserer(cn, "INSERT INTO commande (client_id, adresse_livraison_id, statut) "
                    + "VALUES (" + clientId + ", " + adresseId + ", 'PAYEE')");
            sousId = inserer(cn, "INSERT INTO sous_commande (commande_id, boutique_id, statut) "
                    + "VALUES (" + commandeId + ", " + f.boutiqueId + ", 'PAYEE')");
            inserer(cn, "INSERT INTO ligne_commande (sous_commande_id, offre_id, quantite, prix_unitaire, taux_commission) "
                    + "VALUES (" + sousId + ", " + f.offreId + ", 2, 1000.00, 0.1000)");
        }
    }

    @AfterEach
    void nettoyer() throws Exception {
        Fixture.executer("DELETE FROM expedition WHERE sous_commande_id = " + sousId);
        Fixture.executer("DELETE FROM commande WHERE id = " + commandeId);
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

    private StatutSousCommande statut() {
        return dao.trouverParId(sousId).orElseThrow().getStatut();
    }

    @Test
    void laSousCommandeSeChargeAvecSesLignes() {
        SousCommande sc = dao.trouverParId(sousId).orElseThrow();
        assertEquals(1, sc.getLignes().size());
        assertEquals(0, new java.math.BigDecimal("2000.00").compareTo(sc.getTotal()));
    }

    @Test
    void ordreNormalPreparerPuisExpedier() {
        service.preparer(sousId);
        assertEquals(StatutSousCommande.EN_PREPARATION, statut());
        service.expedier(sousId, "DHL", "SUIVI-123");
        assertEquals(StatutSousCommande.EXPEDIEE, statut());
    }

    @Test
    void onNePeutPasExpedierSansPreparer() {
        assertThrows(RegleMetierException.class, () -> service.expedier(sousId, "DHL", "SUIVI-123"));
        assertEquals(StatutSousCommande.PAYEE, statut());
    }

    @Test
    void onNePeutPasPreparerDeuxFois() {
        service.preparer(sousId);
        assertThrows(RegleMetierException.class, () -> service.preparer(sousId));
    }

    @Test
    void ExpeditionSansNumeroDeSuiviRefusee() {
        service.preparer(sousId);
        assertThrows(RegleMetierException.class, () -> service.expedier(sousId, "DHL", " "));
        assertEquals(StatutSousCommande.EN_PREPARATION, statut());
    }

    @Test
    void laListeParBoutiqueContientLaSousCommande() {
        List<SousCommande> liste = dao.listerParBoutique(f.boutiqueId);
        assertEquals(1, liste.size());
    }
}
