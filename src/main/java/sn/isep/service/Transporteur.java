package sn.isep.service;

/** Contrat d'un transporteur : on peut brancher un vrai transporteur sans toucher au reste. */
public interface Transporteur {
    String nom();

    /** Cree l'envoi chez le transporteur et renvoie le numero de suivi. */
    String creerEnvoi(long sousCommandeId);
}
