package sn.isep.ui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Point d'entrée de l'interface graphique : mvn exec:java -Dexec.mainClass=sn.isep.ui.Application */
public class Application {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // on garde l'apparence par défaut
        }
        SwingUtilities.invokeLater(() -> new FenetreConnexion().setVisible(true));
    }
}
