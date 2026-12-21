package sn.isep.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;

import sn.isep.modele.Utilisateur;

/** Fenêtre principale après la connexion. Les écrans (catalogue, panier, boutique) s'y ajoutent ensuite. */
public class FenetrePrincipale extends JFrame {

    public FenetrePrincipale() {
        super("Place de marché");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        Utilisateur u = Session.utilisateur();

        JLabel bienvenue = new JLabel("Bienvenue, " + u.getNom(), SwingConstants.LEFT);
        bienvenue.setFont(bienvenue.getFont().deriveFont(java.awt.Font.BOLD, 18f));
        JLabel role = new JLabel("Compte " + u.getRole().name().toLowerCase() + " · " + u.getEmail());

        JButton deconnexion = new JButton("Se déconnecter");
        deconnexion.addActionListener(e -> {
            Session.fermer();
            new FenetreConnexion().setVisible(true);
            dispose();
        });

        JPanel entete = new JPanel(new BorderLayout());
        entete.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        JPanel textes = new JPanel(new BorderLayout());
        textes.add(bienvenue, BorderLayout.NORTH);
        textes.add(role, BorderLayout.SOUTH);
        entete.add(textes, BorderLayout.WEST);
        entete.add(deconnexion, BorderLayout.EAST);

        JTabbedPane onglets = new JTabbedPane();
        PanneauPanier panier = new PanneauPanier();
        onglets.addTab("Catalogue", new PanneauCatalogue());
        onglets.addTab("Panier", panier);
        onglets.addChangeListener(e -> {
            if (onglets.getSelectedComponent() == panier) {
                panier.actualiser();
            }
        });

        setLayout(new BorderLayout());
        add(entete, BorderLayout.NORTH);
        add(onglets, BorderLayout.CENTER);
        setPreferredSize(new Dimension(900, 600));
        pack();
        setLocationRelativeTo(null);
    }
}
