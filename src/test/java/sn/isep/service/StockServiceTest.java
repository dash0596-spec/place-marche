package sn.isep.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sn.isep.Fixture;
import sn.isep.dao.MouvementStockDao;
import sn.isep.dao.OffreDao;
import sn.isep.modele.Offre;
import sn.isep.modele.TypeMouvement;
import sn.isep.util.RegleMetierException;

class StockServiceTest {

    private Fixture f;
    private final StockService service = new StockService();
    private final OffreDao offreDao = new OffreDao();
    private final MouvementStockDao mouvementDao = new MouvementStockDao();

    @BeforeEach
    void preparer() throws Exception {
        f = Fixture.creer();
    }

    @AfterEach
    void nettoyer() throws Exception {
        f.supprimer();
    }

    private Offre offre() throws Exception {
        return offreDao.trouverParId(f.offreId).orElseThrow();
    }

    @Test
    void uneEntreeAugmenteLeStockEtEcritLeJournal() throws Exception {
        service.appliquer(f.offreId, TypeMouvement.ENTREE, 5, "Reappro");
        assertEquals(15, offre().getStockPhysique());
        assertEquals(1, mouvementDao.listerParOffre(f.offreId).size());
    }

    @Test
    void rg03_uneSortieSuperieureAuDisponibleEstRefuseeSansRienChanger() throws Exception {
        assertThrows(RegleMetierException.class,
                () -> service.appliquer(f.offreId, TypeMouvement.SORTIE, 50, "Trop"));
        assertEquals(10, offre().getStockPhysique());
        assertEquals(0, mouvementDao.listerParOffre(f.offreId).size());
    }

    @Test
    void uneReservationPuisUneLiberationRedonnentLeStockInitial() throws Exception {
        service.appliquer(f.offreId, TypeMouvement.RESERVATION, 4, "Commande");
        assertEquals(6, offre().getStockDisponible());
        service.appliquer(f.offreId, TypeMouvement.LIBERATION, 4, "Annulation");
        assertEquals(10, offre().getStockDisponible());
        assertEquals(2, mouvementDao.listerParOffre(f.offreId).size());
    }

    @Test
    void rg03_onNePeutPasReserverPlusQueLeDisponible() {
        assertThrows(RegleMetierException.class,
                () -> service.appliquer(f.offreId, TypeMouvement.RESERVATION, 11, "Trop"));
    }

    @Test
    void uneQuantiteNulleOuNegativeEstRefusee() {
        assertThrows(RegleMetierException.class,
                () -> service.appliquer(f.offreId, TypeMouvement.ENTREE, 0, "Zero"));
        assertThrows(RegleMetierException.class,
                () -> service.appliquer(f.offreId, TypeMouvement.ENTREE, -3, "Negatif"));
    }

    @Test
    void unAjustementNegatifEstAutorise() throws Exception {
        service.appliquer(f.offreId, TypeMouvement.AJUSTEMENT, -3, "Inventaire");
        assertEquals(7, offre().getStockPhysique());
    }
}
