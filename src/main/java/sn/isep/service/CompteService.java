package sn.isep.service;

import java.sql.SQLException;
import java.util.Optional;

import sn.isep.dao.UtilisateurDao;
import sn.isep.modele.Utilisateur;
import sn.isep.util.MotDePasse;
import sn.isep.util.RegleMetierException;

/** Inscription et connexion des utilisateurs. */
public class CompteService {

    private static final int LONGUEUR_MIN_MOT_DE_PASSE = 8;

    private final UtilisateurDao utilisateurDao = new UtilisateurDao();

    /** Cree un compte CLIENT. L'e-mail doit etre unique (EF-01) et le mot de passe est hache (RG-15). */
    public Utilisateur inscrire(String nom, String email, String motDePasse, String telephone)
            throws SQLException {
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom est obligatoire.");
        }
        if (email == null || !email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new RegleMetierException("Adresse e-mail invalide.");
        }
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new RegleMetierException("Le mot de passe doit contenir au moins "
                    + LONGUEUR_MIN_MOT_DE_PASSE + " caracteres.");
        }
        String sel = MotDePasse.genererSel();
        String empreinte = MotDePasse.hacher(motDePasse, sel);
        Utilisateur u = new Utilisateur(nom.trim(), email.trim().toLowerCase(), empreinte, sel, telephone);
        return utilisateurDao.creer(u);
    }

    /** Verifie les identifiants. Meme message d'erreur dans les deux cas, pour ne rien reveler. */
    public Utilisateur connecter(String email, String motDePasse) throws SQLException {
        Optional<Utilisateur> trouve = utilisateurDao.trouverParEmail(
                email == null ? "" : email.trim().toLowerCase());
        if (trouve.isEmpty() || motDePasse == null
                || !MotDePasse.verifier(motDePasse, trouve.get().getSel(), trouve.get().getMotDePasseHache())) {
            throw new RegleMetierException("Identifiants incorrects.");
        }
        return trouve.get();
    }
}