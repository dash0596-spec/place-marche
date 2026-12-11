package sn.isep.util;

/** Erreur liee a une regle de gestion (doublon, conflit de version, valeur interdite...). */
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }
}