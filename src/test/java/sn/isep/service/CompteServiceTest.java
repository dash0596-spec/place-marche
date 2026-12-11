package sn.isep.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import sn.isep.Fixture;
import sn.isep.dao.UtilisateurDao;
import sn.isep.modele.Utilisateur;
import sn.isep.util.RegleMetierException;

class CompteServiceTest {

    private static final String MDP = "MotDePasse123";
    private final CompteService service = new CompteService();
    private final UtilisateurDao dao = new UtilisateurDao();

    private String email() {
        return "ctest-" + UUID.randomUUID().toString().substring(0, 8) + "@exemple.sn";
    }

    @AfterEach
    void nettoyer() throws Exception {
        Fixture.executer("DELETE FROM utilisateur WHERE email LIKE 'ctest-%'");
    }

    @Test
    void rg15_leMotDePasseNEstJamaisStockeEnClair() throws Exception {
        Utilisateur u = service.inscrire("Fatou", email(), MDP, null);
        Utilisateur relu = dao.trouverParId(u.getId()).orElseThrow();
        assertNotEquals(MDP, relu.getMotDePasseHache());
        assertFalse(relu.getMotDePasseHache().contains(MDP));
    }

    @Test
    void ef01_lEmailEstUniqueMemeAvecDesMajuscules() throws Exception {
        String e = email();
        service.inscrire("Fatou", e, MDP, null);
        assertThrows(RegleMetierException.class, () -> service.inscrire("Autre", e.toUpperCase(), MDP, null));
    }

    @Test
    void unMotDePasseTropCourtEstRefuse() {
        assertThrows(RegleMetierException.class, () -> service.inscrire("Court", email(), "abc", null));
    }

    @Test
    void laConnexionAvecLesBonsIdentifiantsReussit() throws Exception {
        String e = email();
        service.inscrire("Fatou", e, MDP, null);
        assertEquals("Fatou", service.connecter(e, MDP).getNom());
    }

    @Test
    void laConnexionAvecUnMauvaisMotDePasseEstRefusee() throws Exception {
        String e = email();
        service.inscrire("Fatou", e, MDP, null);
        assertThrows(RegleMetierException.class, () -> service.connecter(e, "MauvaisMotDePasse"));
    }
}
