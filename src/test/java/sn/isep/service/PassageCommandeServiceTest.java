package sn.isep.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import sn.isep.dao.PanierDao;
import sn.isep.modele.ArticleDemande;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

class PassageCommandeServiceTest {

    private Fixture a;
    private Fixture b;
    private long clientId;
    private long adresseId;
    private final PassageCommandeService service = new PassageCommandeService();

    @BeforeEach
    void preparer() throws Exception {
        a = Fixture.creer();
        b = Fixture.creer();
        // Les boutiques des fixtures sont EN_ATTENTE : on les valide pour pouvoir vendre.
        Fixture.executer("UPDATE boutique SET statut = 'VALIDEE' WHERE id IN (" + a.boutiqueId + ", " + b.boutiqueId + ")");
        try (Connection cn = Connexion.ouvrir()) {
            clientId = inserer(cn, "INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) "
                    + "VALUES ('Client Cmd', 'cmdtest-" + System.nanoTime() + "@exemple.sn', 'x', 'x', 'CLIENT')");
            adresseId = inserer(cn, "INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays) "
                    + "VALUES (" + clientId + ", 'Maison', 'Rue 1', 'Dakar', 'Senegal')");
        }
    }

    @AfterEach
    void nettoyer() throws Exception {
        Fixture.executer("DELETE FROM ligne_panier WHERE panier_id IN (SELECT id FROM panier WHERE utilisateur_id = " + clientId + ")");
        Fixture.executer("DELETE FROM panier WHERE utilisateur_id = " + clientId);
        Fixture.executer("DELETE FROM commande WHERE client_id = " + clientId);
        Fixture.executer("DELETE FROM adresse WHERE id = " + adresseId);
        a.supprimer();
        b.supprimer();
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

    private int compter(String sql) throws Exception {
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private int reserve(Fixture f) throws Exception {
        return compter("SELECT stock_reserve FROM offre WHERE id = " + f.offreId);
    }

    @Test
    void uneCommandeCreeUneSousCommandeParBoutiqueEtReserveLeStock() throws Exception {
        long id = service.passer(clientId, adresseId,
                List.of(new ArticleDemande(a.offreId, 3), new ArticleDemande(b.offreId, 2)));
        assertEquals(2, compter("SELECT COUNT(*) FROM sous_commande WHERE commande_id = " + id));
        assertEquals(2, compter("SELECT COUNT(*) FROM ligne_commande l JOIN sous_commande s ON s.id = l.sous_commande_id "
                + "WHERE s.commande_id = " + id));
        assertEquals(3, reserve(a));
        assertEquals(2, reserve(b));
    }

    @Test
    void lePrixEtLaCommissionSontFigesSurLaLigne() throws Exception {
        long id = service.passer(clientId, adresseId, List.of(new ArticleDemande(a.offreId, 1)));
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SELECT l.prix_unitaire, l.taux_commission FROM ligne_commande l "
                     + "JOIN sous_commande s ON s.id = l.sous_commande_id WHERE s.commande_id = " + id)) {
            rs.next();
            assertEquals(0, new BigDecimal("1000.00").compareTo(rs.getBigDecimal(1)));
            assertEquals(0, new BigDecimal("0.1000").compareTo(rs.getBigDecimal(2)));
        }
    }

    @Test
    void rg08_leTauxDeLaBoutiqueEstPrioritaire() throws Exception {
        Fixture.executer("UPDATE boutique SET taux_commission = 0.0500 WHERE id = " + a.boutiqueId);
        long id = service.passer(clientId, adresseId, List.of(new ArticleDemande(a.offreId, 1)));
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SELECT l.taux_commission FROM ligne_commande l "
                     + "JOIN sous_commande s ON s.id = l.sous_commande_id WHERE s.commande_id = " + id)) {
            rs.next();
            assertEquals(0, new BigDecimal("0.0500").compareTo(rs.getBigDecimal(1)));
        }
    }

    @Test
    void rg03_unStockInsuffisantRefuseTouteLaCommande() throws Exception {
        assertThrows(RegleMetierException.class,
                () -> service.passer(clientId, adresseId, List.of(new ArticleDemande(a.offreId, 11))));
        assertEquals(0, compter("SELECT COUNT(*) FROM commande WHERE client_id = " + clientId));
        assertEquals(0, reserve(a));
    }

    @Test
    void siUnArticleEchoueLesReservationsDesAutresSontAnnulees() throws Exception {
        assertThrows(RegleMetierException.class, () -> service.passer(clientId, adresseId,
                List.of(new ArticleDemande(a.offreId, 2), new ArticleDemande(b.offreId, 99))));
        assertEquals(0, reserve(a));
        assertEquals(0, reserve(b));
        assertEquals(0, compter("SELECT COUNT(*) FROM commande WHERE client_id = " + clientId));
    }

    @Test
    void uneBoutiqueNonValideeNePeutPasVendre() throws Exception {
        Fixture.executer("UPDATE boutique SET statut = 'SUSPENDUE' WHERE id = " + a.boutiqueId);
        assertThrows(RegleMetierException.class,
                () -> service.passer(clientId, adresseId, List.of(new ArticleDemande(a.offreId, 1))));
    }

    @Test
    void unPanierVideOuUneAdresseEtrangereSontRefuses() {
        assertThrows(RegleMetierException.class, () -> service.passer(clientId, adresseId, List.of()));
        assertThrows(RegleMetierException.class,
                () -> service.passer(clientId, -1, List.of(new ArticleDemande(a.offreId, 1))));
    }

    @Test
    void depuisLePanierLaCommandeEstCreeEtLePanierVide() throws Exception {
        PanierDao paniers = new PanierDao();
        long panierId = paniers.creer(clientId).getId();
        paniers.ajouterLigne(panierId, a.offreId, 2);
        paniers.ajouterLigne(panierId, b.offreId, 1);

        long id = new CommandeService().passerCommande(clientId, adresseId).getId();

        assertEquals(2, compter("SELECT COUNT(*) FROM sous_commande WHERE commande_id = " + id));
        assertEquals(2, reserve(a));
        assertEquals(1, reserve(b));
        assertEquals(0, compter("SELECT COUNT(*) FROM ligne_panier WHERE panier_id = " + panierId));
    }

    @Test
    void depuisLePanierUnEchecGardeLePanierEtNeReserveRien() throws Exception {
        PanierDao paniers = new PanierDao();
        long panierId = paniers.creer(clientId).getId();
        paniers.ajouterLigne(panierId, a.offreId, 2);
        // Le stock baisse apres l'ajout au panier : la commande doit echouer en entier.
        Fixture.executer("UPDATE offre SET stock_physique = 1 WHERE id = " + a.offreId);

        assertThrows(RegleMetierException.class, () -> new CommandeService().passerCommande(clientId, adresseId));

        assertEquals(0, reserve(a));
        assertEquals(0, compter("SELECT COUNT(*) FROM commande WHERE client_id = " + clientId));
        assertEquals(1, compter("SELECT COUNT(*) FROM ligne_panier WHERE panier_id = " + panierId));
    }

    @Test
    void depuisUnPanierVideLaCommandeEstRefusee() {
        assertThrows(RegleMetierException.class, () -> new CommandeService().passerCommande(clientId, adresseId));
    }
}
