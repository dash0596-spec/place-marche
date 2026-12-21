package sn.isep.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import sn.isep.dao.AdresseClientDao;
import sn.isep.dao.AdresseClientDao.Adresse;
import sn.isep.dao.CatalogueDao;
import sn.isep.dao.CatalogueDao.LigneCatalogue;
import sn.isep.modele.Commande;
import sn.isep.modele.LignePanier;
import sn.isep.modele.Panier;
import sn.isep.service.CommandeService;
import sn.isep.service.PanierService;

/** Panier du client : lignes, adresse de livraison, commande puis paiement. */
public class PanneauPanier extends JPanel {

    private static final String[] COLONNES = {"Produit", "Boutique", "Prix", "Quantité", "Sous-total"};

    private record Contenu(Panier panier, Map<Long, LigneCatalogue> details, List<Adresse> adresses) {
    }

    private final PanierService paniers = new PanierService();
    private final CatalogueDao catalogue = new CatalogueDao();
    private final AdresseClientDao adressesDao = new AdresseClientDao();
    private final CommandeService commandes = new CommandeService();

    private List<LignePanier> lignes = List.of();
    private final DefaultTableModel modele = new DefaultTableModel(COLONNES, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private final JComboBox<Adresse> choixAdresse = new JComboBox<>();
    private final JLabel total = new JLabel("Total : 0 FCFA");
    private final JLabel statut = new JLabel(" ");
    private final JButton boutonCommander = new JButton("Commander");

    public PanneauPanier() {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JButton retirer = new JButton("Retirer la ligne");
        JButton vider = new JButton("Vider le panier");
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        haut.add(retirer);
        haut.add(vider);
        add(haut, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultTableCellRenderer droite = new DefaultTableCellRenderer();
        droite.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int c = 2; c <= 4; c++) {
            table.getColumnModel().getColumn(c).setCellRenderer(droite);
        }
        table.getColumnModel().getColumn(0).setPreferredWidth(260);
        table.getColumnModel().getColumn(1).setPreferredWidth(170);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton nouvelleAdresse = new JButton("Nouvelle adresse…");
        JPanel adresse = new JPanel(new BorderLayout(8, 0));
        adresse.add(new JLabel("Livrer à"), BorderLayout.WEST);
        adresse.add(choixAdresse, BorderLayout.CENTER);
        adresse.add(nouvelleAdresse, BorderLayout.EAST);

        total.setFont(total.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        JPanel commande = new JPanel(new BorderLayout());
        commande.add(statut, BorderLayout.WEST);
        JPanel droiteBas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        droiteBas.add(total);
        droiteBas.add(boutonCommander);
        commande.add(droiteBas, BorderLayout.EAST);

        JPanel bas = new JPanel(new GridLayout(2, 1, 0, 8));
        bas.add(adresse);
        bas.add(commande);
        add(bas, BorderLayout.SOUTH);

        retirer.addActionListener(e -> retirerLigne());
        vider.addActionListener(e -> viderPanier());
        nouvelleAdresse.addActionListener(e -> ajouterAdresse());
        boutonCommander.addActionListener(e -> commander());
    }

    /** Recharge le panier et les adresses (appelé à chaque ouverture de l'onglet). */
    public void actualiser() {
        long clientId = Session.utilisateur().getId();
        Taches.executer(() -> {
            Panier p = paniers.voirPanier(clientId);
            List<Long> ids = p.getLignes().stream().map(LignePanier::getOffreId).toList();
            return new Contenu(p, catalogue.trouverParIds(ids), adressesDao.lister(clientId));
        }, this::afficher, erreur -> statut.setText(erreur));
    }

    private void afficher(Contenu c) {
        lignes = c.panier().getLignes();
        modele.setRowCount(0);
        BigDecimal somme = BigDecimal.ZERO;
        for (LignePanier l : lignes) {
            LigneCatalogue d = c.details().get(l.getOffreId());
            if (d == null) {
                continue;
            }
            BigDecimal sousTotal = d.prix().multiply(BigDecimal.valueOf(l.getQuantite()));
            somme = somme.add(sousTotal);
            modele.addRow(new Object[] {d.produit(), d.boutique(), PanneauCatalogue.formater(d.prix()),
                    l.getQuantite(), PanneauCatalogue.formater(sousTotal)});
        }
        total.setText("Total : " + PanneauCatalogue.formater(somme));
        choixAdresse.removeAllItems();
        for (Adresse a : c.adresses()) {
            choixAdresse.addItem(a);
        }
        boutonCommander.setEnabled(true);
        statut.setText(lignes.isEmpty() ? "Votre panier est vide." : lignes.size() + " article(s)");
    }

    private void retirerLigne() {
        int i = table.getSelectedRow();
        if (i < 0) {
            JOptionPane.showMessageDialog(this, "Choisissez d'abord une ligne.");
            return;
        }
        long offreId = lignes.get(i).getOffreId();
        long clientId = Session.utilisateur().getId();
        Taches.executer(() -> {
            paniers.retirerOffre(clientId, offreId);
            return null;
        }, rien -> actualiser(), erreur -> statut.setText(erreur));
    }

    private void viderPanier() {
        long clientId = Session.utilisateur().getId();
        Taches.executer(() -> {
            paniers.viderPanier(clientId);
            return null;
        }, rien -> actualiser(), erreur -> statut.setText(erreur));
    }

    private void ajouterAdresse() {
        JTextField libelle = new JTextField("Maison");
        JTextField rue = new JTextField();
        JTextField ville = new JTextField();
        JTextField pays = new JTextField("Sénégal");
        JPanel formulaire = new JPanel(new GridLayout(0, 1, 0, 4));
        formulaire.add(new JLabel("Nom de l'adresse"));
        formulaire.add(libelle);
        formulaire.add(new JLabel("Rue"));
        formulaire.add(rue);
        formulaire.add(new JLabel("Ville"));
        formulaire.add(ville);
        formulaire.add(new JLabel("Pays"));
        formulaire.add(pays);
        int choix = JOptionPane.showConfirmDialog(this, formulaire, "Nouvelle adresse de livraison",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }
        if (libelle.getText().isBlank() || rue.getText().isBlank() || ville.getText().isBlank()
                || pays.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Tous les champs sont obligatoires.");
            return;
        }
        long clientId = Session.utilisateur().getId();
        Taches.executer(() -> adressesDao.creer(clientId, libelle.getText().trim(), rue.getText().trim(),
                ville.getText().trim(), pays.getText().trim()), id -> actualiser(),
                erreur -> statut.setText(erreur));
    }

    private void commander() {
        if (lignes.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Votre panier est vide.");
            return;
        }
        Adresse adresse = (Adresse) choixAdresse.getSelectedItem();
        if (adresse == null) {
            JOptionPane.showMessageDialog(this, "Ajoutez d'abord une adresse de livraison.");
            return;
        }
        long clientId = Session.utilisateur().getId();
        boutonCommander.setEnabled(false);
        statut.setText("Commande en cours…");
        Taches.executer(() -> commandes.passerCommande(clientId, adresse.id()), this::payer, erreur -> {
            boutonCommander.setEnabled(true);
            statut.setText(" ");
            JOptionPane.showMessageDialog(this, erreur, "Commande impossible", JOptionPane.WARNING_MESSAGE);
        });
    }

    private void payer(Commande commande) {
        long id = commande.getId();
        new DialogPaiement(javax.swing.SwingUtilities.getWindowAncestor(this), id, commande.getTotal(), paye -> {
            actualiser();
            JOptionPane.showMessageDialog(this, paye
                    ? "Paiement accepté. Votre commande n° " + id + " est payée."
                    : "Commande n° " + id + " enregistrée, en attente de paiement (le stock est réservé).");
        }).setVisible(true);
    }
}
