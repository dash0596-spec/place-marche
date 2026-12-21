package sn.isep.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import sn.isep.modele.ResultatPaiement;
import sn.isep.service.PaiementCommandeService;
import sn.isep.service.PasserelleSimulee;

/** Paiement d'une commande par carte (passerelle simulée : aucun vrai débit). */
public class DialogPaiement extends JDialog {

    private final PaiementCommandeService paiements = new PaiementCommandeService(new PasserelleSimulee());
    private final long commandeId;
    private final JTextField champCarte = new JTextField(20);
    private final JLabel message = new JLabel(" ");
    private final JButton boutonPayer = new JButton("Payer");
    private final Consumer<Boolean> apres;

    /** apres reçoit true si le paiement a réussi. */
    public DialogPaiement(java.awt.Window parent, long commandeId, BigDecimal total, Consumer<Boolean> apres) {
        super(parent, "Paiement de la commande n° " + commandeId, ModalityType.APPLICATION_MODAL);
        this.commandeId = commandeId;
        this.apres = apres;

        JLabel montant = new JLabel("Montant à payer : " + PanneauCatalogue.formater(total));
        montant.setFont(montant.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        JLabel aide = new JLabel("<html>Paiement simulé : aucun vrai débit.<br>"
                + "Un numéro de 12 à 19 chiffres est accepté ; un numéro finissant par 0002 est refusé.</html>");
        message.setForeground(new Color(0xB00020));

        JButton plusTard = new JButton("Payer plus tard");
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.add(plusTard);
        boutons.add(boutonPayer);

        JPanel corps = new JPanel();
        corps.setLayout(new javax.swing.BoxLayout(corps, javax.swing.BoxLayout.Y_AXIS));
        corps.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        corps.add(montant);
        corps.add(javax.swing.Box.createVerticalStrut(8));
        corps.add(aide);
        corps.add(javax.swing.Box.createVerticalStrut(12));
        corps.add(new JLabel("Numéro de carte"));
        corps.add(champCarte);
        corps.add(javax.swing.Box.createVerticalStrut(8));
        corps.add(message);
        corps.add(javax.swing.Box.createVerticalStrut(8));
        corps.add(boutons);

        setLayout(new BorderLayout());
        add(corps, BorderLayout.CENTER);
        getRootPane().setDefaultButton(boutonPayer);
        boutonPayer.addActionListener(e -> payer());
        plusTard.addActionListener(e -> {
            dispose();
            apres.accept(false);
        });
        pack();
        setLocationRelativeTo(parent);
    }

    private void payer() {
        String carte = champCarte.getText().replaceAll("\\s", "");
        // Un nouvel identifiant à chaque tentative ; le même identifiant ne serait jamais débité deux fois (RG-10).
        String transaction = "UI-" + UUID.randomUUID();
        message.setText(" ");
        boutonPayer.setEnabled(false);
        Taches.executer(() -> paiements.payer(commandeId, transaction, carte), (ResultatPaiement r) -> {
            if (r.isReussi()) {
                dispose();
                apres.accept(true);
            } else {
                boutonPayer.setEnabled(true);
                message.setText(r.getMessage());
            }
        }, erreur -> {
            boutonPayer.setEnabled(true);
            message.setText(erreur);
        });
    }
}
