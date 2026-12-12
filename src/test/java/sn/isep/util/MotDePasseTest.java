package sn.isep.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests sans base de donnees : uniquement du calcul. */
class MotDePasseTest {

    @Test
    void deuxSelsDifferentsDonnentDeuxEmpreintesDifferentes() {
        String sel1 = MotDePasse.genererSel();
        String sel2 = MotDePasse.genererSel();
        assertNotEquals(sel1, sel2);
        assertNotEquals(MotDePasse.hacher("MotDePasse123", sel1), MotDePasse.hacher("MotDePasse123", sel2));
    }

    @Test
    void leBonMotDePasseEstAccepte() {
        String sel = MotDePasse.genererSel();
        String empreinte = MotDePasse.hacher("MotDePasse123", sel);
        assertTrue(MotDePasse.verifier("MotDePasse123", sel, empreinte));
    }

    @Test
    void unMauvaisMotDePasseEstRefuse() {
        String sel = MotDePasse.genererSel();
        String empreinte = MotDePasse.hacher("MotDePasse123", sel);
        assertFalse(MotDePasse.verifier("MotDePasse124", sel, empreinte));
    }

    @Test
    void lEmpreinteNeContientPasLeMotDePasse() {
        String empreinte = MotDePasse.hacher("MotDePasse123", MotDePasse.genererSel());
        assertFalse(empreinte.contains("MotDePasse123"));
    }
}
