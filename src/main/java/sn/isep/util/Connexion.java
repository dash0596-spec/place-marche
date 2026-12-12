package sn.isep.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Ouvre les connexions JDBC a partir de config.properties (jamais de mot de passe dans le code). */
public final class Connexion {

    private static final Properties CONFIG = new Properties();

    static {
        try (InputStream in = Connexion.class.getResourceAsStream("/config.properties")) {
            if (in == null) {
                throw new IllegalStateException(
                        "config.properties introuvable : copier config.properties.example et le remplir.");
            }
            CONFIG.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de config.properties impossible", e);
        }
    }

    private Connexion() {
    }

    /** Ouvre une nouvelle connexion. L'appelant doit la fermer (try-with-resources). */
    public static Connection ouvrir() throws SQLException {
        return DriverManager.getConnection(
                CONFIG.getProperty("db.url"),
                CONFIG.getProperty("db.user"),
                CONFIG.getProperty("db.password"));
    }
}