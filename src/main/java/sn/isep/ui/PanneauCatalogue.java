package sn.isep.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import sn.isep.dao.CatalogueDao;
import sn.isep.dao.CatalogueDao.LigneCatalogue;
import sn.isep.service.PanierService;

/** Catalogue : recherche, liste des offres et ajout au panier. */
public class PanneauCatalogue extends JPanel {

    private static final String[] COLONNES = {"Produit", "Marque", "Boutique", "État", "Prix", "Disponible"};

    private final CatalogueDao catalogue = new CatalogueDao();
    private final PanierService paniers = new PanierService();
    private List<LigneCatalogue> lignes = List.of();

    private final JTextField champRecherche = new JTextField(24);
    private final DefaultTableModel modele = new DefaultTableModel(COLONNES, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private final JSpinner quantite = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JButton boutonAjouter = new JButton("Ajouter au panier");
    private final JLabel statut = new JLabel(" ");

    public PanneauCatalogue() {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JButton boutonRechercher = new JButton("Rechercher");
        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        haut.add(new JLabel("Produit ou marque"));
        haut.add(champRecherche);
        haut.add(boutonRechercher);
        add(haut, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(false);
        DefaultTableCellRenderer droite = new DefaultTableCellRenderer();
        droite.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(4).setCellRenderer(droite);
        table.getColumnModel().getColumn(5).setCellRenderer(droite);
        table.getColumnModel().getColumn(0).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(170);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bas = new JPanel(new BorderLayout());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(new JLabel("Quantité"));
        actions.add(quantite);
        actions.add(boutonAjouter);
        bas.add(statut, BorderLayout.WEST);
        bas.add(actions, BorderLayout.EAST);
        add(bas, BorderLayout.SOUTH);

        boutonRechercher.addActionListener(e -> charger());
        champRecherche.addActionListener(e -> charger());
        boutonAjouter.addActionListener(e -> ajouterAuPanier());
        charger();
    }

    private void charger() {
        statut.setText("Chargement…");
        Taches.executer(() -> catalogue.rechercher(champRecherche.getText()), resultat -> {
            lignes = resultat;
            modele.setRowCount(0);
            for (LigneCatalogue l : resultat) {
                modele.addRow(new Object[] {l.produit(), l.marque() == null ? "" : l.marque(), l.boutique(),
                        l.etat().equals("NEUF") ? "Neuf" : "Occasion", formater(l.prix()), l.disponible()});
            }
            statut.setText(resultat.size() + " offre(s)");
        }, erreur -> statut.setText(erreur));
    }

    private void ajouterAuPanier() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Choisissez d'abord une offre dans la liste.");
            return;
        }
        LigneCatalogue l = lignes.get(ligne);
        int q = (Integer) quantite.getValue();
        long clientId = Session.utilisateur().getId();
        boutonAjouter.setEnabled(false);
        Taches.executer(() -> {
            paniers.ajouterOffre(clientId, l.offreId(), q);
            return null;
        }, rien -> {
            boutonAjouter.setEnabled(true);
            statut.setText(q + " × " + l.produit() + " ajouté au panier");
        }, erreur -> {
            boutonAjouter.setEnabled(true);
            JOptionPane.showMessageDialog(this, erreur, "Ajout impossible", JOptionPane.WARNING_MESSAGE);
        });
    }

    /** 12500 devient « 12 500 FCFA » (espace ordinaire, lisible dans toutes les polices). */
    static String formater(BigDecimal prix) {
        String texte = String.format(Locale.FRANCE, "%,.0f", prix);
        return texte.replace('\u202f', ' ').replace('\u00a0', ' ') + " FCFA";
    }
}
