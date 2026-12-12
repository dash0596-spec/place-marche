package sn.isep.util;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Petit programme pour verifier la connexion a MySQL. */
public class TestConnexion {

    public static void main(String[] args) {
        try (Connection cn = Connexion.ouvrir();
             Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'place_marche'")) {
            rs.next();
            System.out.println("Connexion OK. Tables dans place_marche : " + rs.getInt(1));
        } catch (SQLException e) {
            System.out.println("ECHEC : " + e.getMessage());
        }
    }
}