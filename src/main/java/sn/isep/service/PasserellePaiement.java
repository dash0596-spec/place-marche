package sn.isep.service;

import java.math.BigDecimal;

import sn.isep.modele.ResultatPaiement;

/** Contrat d'une passerelle de paiement : on peut brancher une vraie passerelle sans toucher au reste. */
public interface PasserellePaiement {
    ResultatPaiement payer(String idTransaction, BigDecimal montant, String numeroCarte);
}
