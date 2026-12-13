package sn.isep.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import sn.isep.modele.ResultatPaiement;
import sn.isep.util.Connexion;
import sn.isep.util.RegleMetierException;

/**
 * Paiement d'une commande, en une transaction.
 * RG-10 : un meme id de transaction n'est jamais debite deux fois (on renvoie le resultat deja enregistre).
 * Succes : paiement REUSSI, commande et sous-commandes PAYEE, reservation de stock transformee en sortie.
 * Echec : paiement ECHEC, la commande reste payable (nouvelle tentative avec un nouvel id).
 */
public class PaiementCommandeService {

    private final PasserellePaiement passerelle;

    public PaiementCommandeService(PasserellePaiement passerelle) {
        this.passerelle = passerelle;
    }

    public ResultatPaiement payer(long commandeId, String idTransaction, String numeroCarte) {
        if (idTransaction == null || idTransaction.isBlank()) {
            throw new RegleMetierException("L'identifiant de transaction est obligatoire.");
        }
        try (Connection cn = Connexion.ouvrir()) {
            cn.setAutoCommit(false);
            try {
                ResultatPaiement res = traiter(cn, commandeId, idTransaction.trim(), numeroCarte);
                cn.commit();
                return res;
            } catch (RuntimeException | SQLException e) {
                cn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Paiement impossible", e);
        }
    }

    private ResultatPaiement traiter(Connection cn, long commandeId, String idTransaction, String carte)
            throws SQLException {
        // Verrouille la commande : deux paiements simultanes se mettent en file.
        String statutCommande;
        try (PreparedStatement ps = cn.prepareStatement("SELECT statut FROM commande WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new RegleMetierException("Commande introuvable.");
                statutCommande = rs.getString(1);
            }
        }

        // RG-10 : transaction deja connue ?
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT commande_id, statut FROM paiement WHERE id_transaction = ?")) {
            ps.setString(1, idTransaction);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    if (rs.getLong(1) != commandeId) {
                        throw new RegleMetierException("Cet identifiant de transaction est deja utilise.");
                    }
                    boolean ok = "REUSSI".equals(rs.getString(2));
                    return new ResultatPaiement(ok, "Transaction deja enregistree (aucun nouveau debit).");
                }
            }
        }

        if (!"EN_ATTENTE_PAIEMENT".equals(statutCommande)) {
            throw new RegleMetierException("Cette commande ne peut plus etre payee (statut " + statutCommande + ").");
        }

        // Lignes de la commande (lues d'abord, modifiees ensuite).
        List<long[]> lignes = new ArrayList<>();   // {offreId, quantite}
        BigDecimal montant = BigDecimal.ZERO;
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT l.offre_id, l.quantite, l.prix_unitaire FROM ligne_commande l "
              + "JOIN sous_commande s ON s.id = l.sous_commande_id WHERE s.commande_id = ?")) {
            ps.setLong(1, commandeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lignes.add(new long[] {rs.getLong(1), rs.getInt(2)});
                    montant = montant.add(rs.getBigDecimal(3).multiply(BigDecimal.valueOf(rs.getInt(2))));
                }
            }
        }
        if (lignes.isEmpty() || montant.signum() <= 0) {
            throw new RegleMetierException("Commande vide : rien a payer.");
        }

        executer(cn, "INSERT INTO paiement (commande_id, id_transaction, montant, statut) VALUES (?, ?, ?, 'EN_ATTENTE')",
                commandeId, idTransaction, montant);

        ResultatPaiement res = passerelle.payer(idTransaction, montant, carte);

        if (!res.isReussi()) {
            executer(cn, "UPDATE paiement SET statut = 'ECHEC' WHERE id_transaction = ?", idTransaction);
            return res;
        }

        executer(cn, "UPDATE paiement SET statut = 'REUSSI' WHERE id_transaction = ?", idTransaction);
        executer(cn, "UPDATE commande SET statut = 'PAYEE' WHERE id = ?", commandeId);
        executer(cn, "UPDATE sous_commande SET statut = 'PAYEE' WHERE commande_id = ? AND statut = 'EN_ATTENTE'", commandeId);

        // La reservation devient une sortie reelle de stock.
        for (long[] l : lignes) {
            executer(cn, "UPDATE offre SET stock_physique = stock_physique - ?, stock_reserve = stock_reserve - ?, "
                    + "version = version + 1 WHERE id = ?", (int) l[1], (int) l[1], l[0]);
            executer(cn, "INSERT INTO mouvement_stock (offre_id, type, quantite, motif) VALUES (?, 'SORTIE', ?, 'Paiement commande')",
                    l[0], (int) l[1]);
        }
        return res;
    }

    private void executer(Connection cn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }
}
