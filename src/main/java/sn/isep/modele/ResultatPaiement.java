package sn.isep.modele;

/** Reponse d'une passerelle de paiement : accepte ou refuse, avec un message. */
public class ResultatPaiement {
    private final boolean reussi;
    private final String message;

    public ResultatPaiement(boolean reussi, String message) {
        this.reussi = reussi;
        this.message = message;
    }

    public boolean isReussi() { return reussi; }
    public String getMessage() { return message; }
}
