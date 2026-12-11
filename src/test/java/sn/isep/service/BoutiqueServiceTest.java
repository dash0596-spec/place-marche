package sn.isep.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import sn.isep.Fixture;
import sn.isep.dao.UtilisateurDao;
import sn.isep.modele.Boutique;
import sn.isep.modele.Role;
import sn.isep.modele.StatutBoutique;
import sn.isep.modele.Utilisateur;
import sn.isep.util.RegleMetierException;

class BoutiqueServiceTest {

    private final BoutiqueService service = new BoutiqueService();
    private final CompteService comptes = new CompteService();
    private final UtilisateurDao utilisateurs = new UtilisateurDao();

    @AfterEach
    void nettoyer() throws Exception {
        Fixture.executer("DELETE FROM boutique WHERE nom LIKE 'BTest %'");
        Fixture.executer("DELETE FROM utilisateur WHERE email LIKE 'btest-%'");
    }

    private Utilisateur proprietaire() throws Exception {
        return comptes.inscrire("Awa", "btest-" + UUID.randomUUID().toString().substring(0, 8) + "@exemple.sn",
                "MotDePasse123", null);
    }

    private String nom() {
        return "BTest " + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void uneBoutiqueOuverteEstEnAttente() throws Exception {
        Boutique b = service.ouvrir(proprietaire().getId(), nom(), "Essai", "Wave 77");
        assertEquals(StatutBoutique.EN_ATTENTE, b.getStatut());
    }

    @Test
    void unNomDeBoutiqueEnDoubleEstRefuse() throws Exception {
        Utilisateur u = proprietaire();
        String n = nom();
        service.ouvrir(u.getId(), n, "Essai", "Wave 77");
        assertThrows(RegleMetierException.class, () -> service.ouvrir(u.getId(), n, "Autre", "Wave 77"));
    }

    @Test
    void laValidationPasseLeProprietaireEnVendeur() throws Exception {
        Utilisateur u = proprietaire();
        Boutique b = service.ouvrir(u.getId(), nom(), "Essai", "Wave 77");
        service.valider(b.getId());
        assertEquals(Role.VENDEUR, utilisateurs.trouverParId(u.getId()).orElseThrow().getRole());
    }

    @Test
    void uneBoutiqueDejaValideeNePeutPasEtreRevalidee() throws Exception {
        Boutique b = service.ouvrir(proprietaire().getId(), nom(), "Essai", "Wave 77");
        service.valider(b.getId());
        assertThrows(RegleMetierException.class, () -> service.valider(b.getId()));
    }

    @Test
    void seuleUneBoutiqueValideePeutEtreSuspendue() throws Exception {
        Boutique b = service.ouvrir(proprietaire().getId(), nom(), "Essai", "Wave 77");
        assertThrows(RegleMetierException.class, () -> service.suspendre(b.getId()));
    }
}
