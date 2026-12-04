package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Gestiona la connexió a MySQL amb DriverManager.
 *
 * Els valors per defecte es poden canviar aquí o bé amb variables d'entorn
 * (DB_URL, DB_USER, DB_PASSWORD), sense haver de recompilar.
 */
public class Connexio {
    private static final String URL = valor("DB_URL", 
    "jdbc:mysql://localhost:3306/botiga?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=UTF-8");
    private static final String USER = valor("DB_USER", "root");
    private static final String PASSWORD = valor("DB_PASSWORD", "ezequiel");

    private Connexio() {}

    /** Retorna una connexió NOVA cada vegada. Qui la demana l'ha de tancar (try-with-resources). */
    public static Connection getConnection() throws SQLException 
    {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String valor(String variable, String perDefecte) 
    {
        String v = System.getenv(variable);
        return (v == null || v.isBlank()) ? perDefecte : v;
    }
}
