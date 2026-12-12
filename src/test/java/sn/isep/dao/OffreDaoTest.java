package sn.isep.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sn.isep.Fixture;
import sn.isep.modele.EtatOffre;
import sn.isep.modele.Offre;
import sn.isep.util.RegleMetierException;

class OffreDaoTest {

    private Fixture f;
    private final OffreDao dao = new OffreDao();

    @BeforeEach
    void preparer() throws Exception {
        f = Fixture.creer();
    }

    @AfterEach
    void nettoyer() throws Exception {
        f.supprimer();
    }

    @Test
    void rg02_uneOffreEnDoubleEstRefusee() {
        assertThrows(RegleMetierException.class, () ->
                dao.creer(new Offre(f.boutiqueId, f.produitId, new BigDecimal("99.00"), 1, 0, EtatOffre.NEUF)));
    }

    @Test
    void rg02_lMemeProduitEnOccasionEstAccepte() throws Exception {
        Offre o = dao.creer(new Offre(f.boutiqueId, f.produitId, new BigDecimal("500.00"), 1, 0, EtatOffre.OCCASION));
        assertNotNull(o.getId());
    }

    @Test
    void rg07_uneModificationConcurrenteEstRefusee() throws Exception {
        Offre a1 = dao.trouverParId(f.offreId).orElseThrow();
        Offre a2 = dao.trouverParId(f.offreId).orElseThrow();
        a1.setPrix(new BigDecimal("1400.00"));
        dao.modifier(a1);
        a2.setPrix(new BigDecimal("1300.00"));
        assertThrows(RegleMetierException.class, () -> dao.modifier(a2));
        Offre finale = dao.trouverParId(f.offreId).orElseThrow();
        assertEquals(0, new BigDecimal("1400.00").compareTo(finale.getPrix()));
        assertEquals(1, finale.getVersion());
    }

    @Test
    void unPrixNegatifEstRefuse() {
        assertThrows(RegleMetierException.class, () ->
                dao.creer(new Offre(f.boutiqueId, f.produitId, new BigDecimal("-5.00"), 1, 0, EtatOffre.OCCASION)));
    }
}
