package sn.isep.util;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hachage des mots de passe avec PBKDF2 (RG-15) : jamais de mot de passe en clair en base. */
public final class MotDePasse {

    private static final int ITERATIONS = 120_000;
    private static final int TAILLE_CLE_BITS = 256;
    private static final int TAILLE_SEL_OCTETS = 16;

    private MotDePasse() {
    }

    /** Genere un sel aleatoire (encode en Base64) : un sel different par utilisateur. */
    public static String genererSel() {
        byte[] sel = new byte[TAILLE_SEL_OCTETS];
        new SecureRandom().nextBytes(sel);
        return Base64.getEncoder().encodeToString(sel);
    }

    /** Calcule l'empreinte PBKDF2 du mot de passe avec le sel donne. */
    public static String hacher(String motDePasse, String selBase64) {
        PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), Base64.getDecoder().decode(selBase64),
                ITERATIONS, TAILLE_CLE_BITS);
        try {
            byte[] empreinte = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(empreinte);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Hachage impossible", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Compare en temps constant le mot de passe saisi avec l'empreinte enregistree. */
    public static boolean verifier(String motDePasse, String selBase64, String empreinteBase64) {
        byte[] calculee = hacher(motDePasse, selBase64).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(calculee, empreinteBase64.getBytes(StandardCharsets.UTF_8));
    }
}