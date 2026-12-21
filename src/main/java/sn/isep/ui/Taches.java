package sn.isep.ui;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

import javax.swing.SwingWorker;

import sn.isep.util.RegleMetierException;

/** Lance un travail (base de données) hors du fil d'affichage, puis rend le résultat à l'écran. */
public final class Taches {

    private Taches() {
    }

    public static <T> void executer(Callable<T> travail, Consumer<T> siReussi, Consumer<String> siErreur) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return travail.call();
            }

            @Override
            protected void done() {
                try {
                    siReussi.accept(get());
                } catch (Throwable e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    siErreur.accept(message(cause));
                }
            }
        }.execute();
    }

    /** Un message lisible : les règles de gestion sont affichées telles quelles. */
    public static String message(Throwable cause) {
        if (cause instanceof RegleMetierException) {
            return cause.getMessage();
        }
        if (cause instanceof java.sql.SQLException) {
            return "Erreur de base de données : " + cause.getMessage();
        }
        if (cause instanceof ExceptionInInitializerError && cause.getCause() != null) {
            return "Configuration : " + cause.getCause().getMessage();
        }
        return "Erreur inattendue : " + cause;
    }
}
