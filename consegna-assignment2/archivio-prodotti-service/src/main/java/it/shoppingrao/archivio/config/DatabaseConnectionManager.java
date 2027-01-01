package it.shoppingrao.archivio.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Gestore connessioni JDBC verso il database SQL dedicato dell'archivio prodotti.
 */
public final class DatabaseConnectionManager {

    static {
        try {
            Class.forName(AppConfig.getDbDriver());
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("Driver JDBC non trovato: " + e.getMessage());
        }
    }

    private DatabaseConnectionManager() {
    }

    /**
     * Apre una nuova connessione JDBC utilizzando i parametri letti da config.properties.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                AppConfig.getDbUrl(),
                AppConfig.getDbUsername(),
                AppConfig.getDbPassword()
        );
    }
}
