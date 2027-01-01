package it.shoppingrao.archivio.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Carica le configurazioni esterne (DB e credenziali admin) da config.properties.
 * Permette override opzionale tramite variabili d'ambiente per ambienti containerizzati.
 */
public final class AppConfig {

    private static final String CONFIG_FILE = "config.properties";
    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream is = AppConfig.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (is == null) {
                throw new IllegalStateException("File di configurazione '" + CONFIG_FILE + "' non trovato nel classpath.");
            }
            PROPERTIES.load(is);
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Impossibile caricare '" + CONFIG_FILE + "': " + e.getMessage());
        }
    }

    private AppConfig() {
    }

    public static String getDbDriver() {
        return getProperty("db.driver", "ARCHIVIO_DB_DRIVER");
    }

    public static String getDbUrl() {
        return getProperty("db.url", "ARCHIVIO_DB_URL");
    }

    public static String getDbUsername() {
        return getProperty("db.username", "ARCHIVIO_DB_USER");
    }

    public static String getDbPassword() {
        return getProperty("db.password", "ARCHIVIO_DB_PASSWORD");
    }

    public static String getAdminUsername() {
        return getProperty("admin.username", "ARCHIVIO_ADMIN_USER");
    }

    public static String getAdminPassword() {
        return getProperty("admin.password", "ARCHIVIO_ADMIN_PASSWORD");
    }

    public static int getApiRandomLimit() {
        String val = getProperty("api.random.limit", "ARCHIVIO_API_RANDOM_LIMIT");
        try {
            int parsed = Integer.parseInt(val);
            return parsed > 0 ? parsed : 15;
        } catch (NumberFormatException e) {
            return 15;
        }
    }

    private static String getProperty(String key, String envVar) {
        String env = System.getenv(envVar);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String value = PROPERTIES.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Proprietà obbligatoria '" + key + "' mancante in " + CONFIG_FILE);
        }
        return value.trim();
    }
}
