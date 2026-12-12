package sn.isep.service;

import java.math.BigDecimal;

import sn.isep.modele.ResultatPaiement;

/**
 * Passerelle de TEST (aucun vrai paiement). Regles :
 * numero vide ou de moins de 12 chiffres : refuse ; numero finissant par 0002 : carte refusee ; sinon accepte.
 */
public class PasserelleSimulee implements PasserellePaiement {

    @Override
    public ResultatPaiement payer(String idTransaction, BigDecimal montant, String numeroCarte) {
        if (numeroCarte == null || !numeroCarte.matches("\\d{12,19}")) {
            return new ResultatPaiement(false, "Numero de carte invalide.");
        }
        if (numeroCarte.endsWith("0002")) {
            return new ResultatPaiement(false, "Carte refusee par la banque (simulation).");
        }
        return new ResultatPaiement(true, "Paiement accepte (simulation).");
    }
}
