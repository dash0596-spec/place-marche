package sn.isep.service;

/** Transporteur de TEST : genere un numero de suivi, n'envoie rien. */
public class TransporteurSimule implements Transporteur {

    @Override
    public String nom() {
        return "TransporteurSimule";
    }

    @Override
    public String creerEnvoi(long sousCommandeId) {
        return "SIM-" + sousCommandeId + "-" + Long.toString(System.nanoTime(), 36).toUpperCase();
    }
}
