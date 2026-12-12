package sn.isep.service;

import java.sql.SQLException;

import sn.isep.dao.BoutiqueDao;
import sn.isep.dao.ReleveVendeurDao;
import sn.isep.modele.ReleveVendeur;
import sn.isep.util.RegleMetierException;

public class ReleveService {

    private final ReleveVendeurDao dao = new ReleveVendeurDao();
    private final BoutiqueDao boutiques = new BoutiqueDao();

    /** Releve d'une boutique existante (le proprietaire consulte la sienne). */
    public ReleveVendeur releve(long boutiqueId) {
        try {
            if (boutiques.trouverParId(boutiqueId).isEmpty()) {
                throw new RegleMetierException("Boutique introuvable.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lecture de la boutique impossible", e);
        }
        return dao.calculer(boutiqueId);
    }
}
