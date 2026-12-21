package sn.isep.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import sn.isep.modele.Utilisateur;
import sn.isep.service.CompteService;

/** Fenêtre d'accueil : connexion et création de compte client. */
public class FenetreConnexion extends JFrame {

    private final CompteService comptes = new CompteService();

    private final JTextField champEmail = new JTextField(22);
    private final JPasswordField champMotDePasse = new JPasswordField(22);
    private final JLabel messageConnexion = new JLabel(" ");

    private final JTextField champNom = new JTextField(22);
    private final JTextField champEmailInscription = new JTextField(22);
    private final JTextField champTelephone = new JTextField(22);
    private final JPasswordField champMotDePasseInscription = new JPasswordField(22);
    private final JLabel messageInscription = new JLabel(" ");

    private final JButton boutonConnexion = new JButton("Se connecter");
    private final JButton boutonInscription = new JButton("Créer mon compte");

    public FenetreConnexion() {
        super("Place de marché : connexion");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel titre = new JLabel("Place de marché", SwingConstants.CENTER);
        titre.setFont(titre.getFont().deriveFont(java.awt.Font.BOLD, 24f));
        titre.setBorder(BorderFactory.createEmptyBorder(18, 10, 8, 10));

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Connexion", panneauConnexion());
        onglets.addTab("Créer un compte", panneauInscription());

        setLayout(new BorderLayout());
        add(titre, BorderLayout.NORTH);
        add(onglets, BorderLayout.CENTER);

        getRootPane().setDefaultButton(boutonConnexion);
        setMinimumSize(new Dimension(460, 420));
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel panneauConnexion() {
        JPanel p = formulaire();
        ajouter(p, 0, "Adresse e-mail", champEmail);
        ajouter(p, 1, "Mot de passe", champMotDePasse);
        messageConnexion.setForeground(new Color(0xB00020));
        ligne(p, 2, messageConnexion);
        ligne(p, 3, boutonConnexion);
        boutonConnexion.addActionListener(e -> connecter());
        return p;
    }

    private JPanel panneauInscription() {
        JPanel p = formulaire();
        ajouter(p, 0, "Nom complet", champNom);
        ajouter(p, 1, "Adresse e-mail", champEmailInscription);
        ajouter(p, 2, "Téléphone (facultatif)", champTelephone);
        ajouter(p, 3, "Mot de passe (8 caractères minimum)", champMotDePasseInscription);
        messageInscription.setForeground(new Color(0xB00020));
        ligne(p, 4, messageInscription);
        ligne(p, 5, boutonInscription);
        boutonInscription.addActionListener(e -> inscrire());
        return p;
    }

    private static JPanel formulaire() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(14, 24, 18, 24));
        return p;
    }

    private static void ajouter(JPanel p, int ligne, String libelle, java.awt.Component champ) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = ligne * 2;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(8, 0, 2, 0);
        p.add(new JLabel(libelle), c);
        GridBagConstraints d = new GridBagConstraints();
        d.gridx = 0;
        d.gridy = ligne * 2 + 1;
        d.fill = GridBagConstraints.HORIZONTAL;
        d.weightx = 1;
        p.add(champ, d);
    }

    private static void ligne(JPanel p, int ligne, java.awt.Component c) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.gridy = ligne * 2;
        g.gridheight = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(14, 0, 0, 0);
        p.add(c, g);
    }

    private void connecter() {
        String email = champEmail.getText();
        String mdp = new String(champMotDePasse.getPassword());
        messageConnexion.setText(" ");
        boutonConnexion.setEnabled(false);
        Taches.executer(() -> comptes.connecter(email, mdp), this::ouvrirSession, erreur -> {
            boutonConnexion.setEnabled(true);
            messageConnexion.setText(erreur);
        });
    }

    private void inscrire() {
        String nom = champNom.getText();
        String email = champEmailInscription.getText();
        String tel = champTelephone.getText().isBlank() ? null : champTelephone.getText().trim();
        String mdp = new String(champMotDePasseInscription.getPassword());
        messageInscription.setText(" ");
        boutonInscription.setEnabled(false);
        Taches.executer(() -> {
            comptes.inscrire(nom, email, mdp, tel);
            return comptes.connecter(email, mdp);
        }, this::ouvrirSession, erreur -> {
            boutonInscription.setEnabled(true);
            messageInscription.setText(erreur);
        });
    }

    private void ouvrirSession(Utilisateur u) {
        Session.ouvrir(u);
        new FenetrePrincipale().setVisible(true);
        dispose();
    }
}
