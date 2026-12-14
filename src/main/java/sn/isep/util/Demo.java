package sn.isep.util;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import sn.isep.dao.BoutiqueDao;
import sn.isep.dao.CategorieDao;
import sn.isep.dao.OffreDao;
import sn.isep.dao.ProduitDao;
import sn.isep.dao.UtilisateurDao;
import sn.isep.modele.ArticleDemande;
import sn.isep.modele.Boutique;
import sn.isep.modele.Categorie;
import sn.isep.modele.EtapeSuivi;
import sn.isep.modele.EtatOffre;
import sn.isep.modele.Offre;
import sn.isep.modele.Produit;
import sn.isep.modele.ReleveVendeur;
import sn.isep.modele.ResultatPaiement;
import sn.isep.modele.Utilisateur;
import sn.isep.service.PaiementCommandeService;
import sn.isep.service.PasserelleSimulee;
import sn.isep.service.PassageCommandeService;
import sn.isep.service.ReleveService;
import sn.isep.service.SousCommandeService;
import sn.isep.service.SuiviLivraisonService;
import sn.isep.service.TransporteurSimule;

/**
 * Demonstration en ligne de commande : deroule tout le parcours d'une commande
 * (stock, commande, paiement refuse puis accepte, preparation, expedition,
 * livraison, releve vendeur) et affiche chaque etape.
 *
 * Lancement : mvn -q org.codehaus.mojo:exec-maven-plugin:3.1.0:java "-Dexec.mainClass=sn.isep.util.Demo"
 */
public class Demo {

    public static void main(String[] args) throws Exception {
        String s = Long.toString(System.nanoTime(), 36);

        titre("0. Preparation : un vendeur, sa boutique, un produit en vente, un client");
        Utilisateur vendeur = new UtilisateurDao().creer(new Utilisateur("Vendeur Demo", "demo-v-" + s + "@exemple.sn", "x", "x", null));
        Boutique boutique = new BoutiqueDao().creer(new Boutique(vendeur.getId(), "Boutique Demo " + s, "Demo", "Wave 77 000 00 00"));
        sql("UPDATE boutique SET statut = 'VALIDEE' WHERE id = " + boutique.getId());
        Categorie cat = new CategorieDao().creer(new Categorie(null, "Demo " + s, null));
        Produit produit = new ProduitDao().creer(new Produit(cat.getId(), "Casque Bluetooth " + s, "Casque sans fil", "MarqueDemo"));
        Offre offre = new OffreDao().creer(new Offre(boutique.getId(), produit.getId(), new BigDecimal("25000.00"), 10, 2, EtatOffre.NEUF));
        long clientId = insere("INSERT INTO utilisateur (nom, email, mot_de_passe_hache, sel, role) VALUES ('Client Demo', 'demo-c-" + s + "@exemple.sn', 'x', 'x', 'CLIENT')");
        long adresseId = insere("INSERT INTO adresse (utilisateur_id, libelle, rue, ville, pays) VALUES (" + clientId + ", 'Maison', 'Rue 1', 'Dakar', 'Senegal')");
        System.out.println("Boutique : Boutique Demo " + s + " (validee)");
        System.out.println("Offre : Casque Bluetooth a 25000 FCFA, neuf");
        stock(offre.getId());

        titre("1. Le client commande 3 casques : le stock est reserve");
        PassageCommandeService passage = new PassageCommandeService();
        long commandeId = passage.passer(clientId, adresseId, List.of(new ArticleDemande(offre.getId(), 3)));
        System.out.println("Commande n°" + commandeId + " creee, statut : " + texte("SELECT statut FROM commande WHERE id = " + commandeId));
        stock(offre.getId());

        titre("2. Commande impossible : 50 casques alors que le stock est de 10");
        try {
            passage.passer(clientId, adresseId, List.of(new ArticleDemande(offre.getId(), 50)));
            System.out.println("(inattendu) la commande a ete acceptee");
        } catch (RuntimeException e) {
            System.out.println("Refusee comme prevu : " + e.getMessage());
        }
        stock(offre.getId());

        titre("3. Paiement refuse (carte se terminant par 0002) : la commande reste payable");
        PaiementCommandeService paiement = new PaiementCommandeService(new PasserelleSimulee());
        ResultatPaiement refus = paiement.payer(commandeId, "TX-DEMO-1-" + s, "4000000000000002");
        System.out.println("Resultat : " + (refus.isReussi() ? "REUSSI" : "REFUSE") + " - " + refus.getMessage());
        System.out.println("Statut commande : " + texte("SELECT statut FROM commande WHERE id = " + commandeId));

        titre("4. Paiement accepte : la reservation devient une sortie de stock");
        String tx = "TX-DEMO-2-" + s;
        ResultatPaiement ok = paiement.payer(commandeId, tx, "4111111111111111");
        System.out.println("Resultat : " + (ok.isReussi() ? "REUSSI" : "REFUSE") + " - " + ok.getMessage());
        System.out.println("Statut commande : " + texte("SELECT statut FROM commande WHERE id = " + commandeId));
        stock(offre.getId());

        titre("5. Meme paiement renvoye (double clic) : pas de double debit");
        ResultatPaiement encore = paiement.payer(commandeId, tx, "4111111111111111");
        System.out.println("Resultat : " + encore.getMessage());
        System.out.println("Nombre de paiements enregistres pour cette transaction : "
                + texte("SELECT COUNT(*) FROM paiement WHERE id_transaction = '" + tx + "'"));

        titre("6. Le vendeur prepare puis expedie son colis");
        long sousId = Long.parseLong(texte("SELECT id FROM sous_commande WHERE commande_id = " + commandeId));
        new SousCommandeService().preparer(sousId);
        System.out.println("Sous-commande " + sousId + " : " + texte("SELECT statut FROM sous_commande WHERE id = " + sousId));
        SuiviLivraisonService suivi = new SuiviLivraisonService(new TransporteurSimule());
        String numero = suivi.expedier(sousId);
        System.out.println("Expediee, numero de suivi : " + numero);

        titre("7. Suivi de livraison");
        suivi.enregistrer(sousId, EtapeSuivi.EN_TRANSIT);
        System.out.println("Etape : EN_TRANSIT");
        suivi.enregistrer(sousId, EtapeSuivi.LIVREE);
        System.out.println("Etape : LIVREE");
        System.out.println("Sous-commande : " + texte("SELECT statut FROM sous_commande WHERE id = " + sousId));
        System.out.println("Commande      : " + texte("SELECT statut FROM commande WHERE id = " + commandeId));

        titre("8. Releve du vendeur (commission de la plateforme deduite)");
        ReleveVendeur r = new ReleveService().releve(boutique.getId());
        System.out.println("Brut acquis       : " + r.getBrutAcquis() + " FCFA");
        System.out.println("Commission (10 %) : " + r.getCommissionAcquise() + " FCFA");
        System.out.println("Net a reverser    : " + r.getNetAcquis() + " FCFA");

        titre("9. Regle metier : on ne peut pas sauter une etape");
        try {
            suivi.enregistrer(sousId, EtapeSuivi.ECHEC);
            System.out.println("(inattendu) accepte");
        } catch (RuntimeException e) {
            System.out.println("Refuse comme prevu : " + e.getMessage());
        }

        System.out.println("\nDemonstration terminee. Les donnees 'Demo' restent dans la base de donnees.");
    }

    // ------------------------------------------------------------ utilitaires

    private static void titre(String t) {
        System.out.println("\n=== " + t + " ===");
    }

    private static void stock(long offreId) throws Exception {
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SELECT stock_physique, stock_reserve FROM offre WHERE id = " + offreId)) {
            rs.next();
            int phys = rs.getInt(1);
            int res = rs.getInt(2);
            System.out.println("Stock : physique " + phys + ", reserve " + res + ", disponible " + (phys - res));
        }
    }

    private static String texte(String sql) throws Exception {
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    private static void sql(String sql) throws Exception {
        try (Connection cn = Connexion.ouvrir(); Statement st = cn.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    private static long insere(String sql) throws Exception {
        try (Connection cn = Connexion.ouvrir();
             PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }
}
