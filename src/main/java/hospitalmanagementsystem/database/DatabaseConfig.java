package hospitalmanagementsystem.database;

public final class DatabaseConfig {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC";

    private DatabaseConfig() {
    }

    public static String getUrl() {
        return setting("hms.db.url", "HMS_DB_URL", DEFAULT_URL);
    }

    public static String getUser() {
        return setting("hms.db.user", "HMS_DB_USER", "root");
    }

    public static String getPassword() {
        return setting("hms.db.password", "HMS_DB_PASSWORD", "");
    }

    private static String setting(String propertyName, String environmentName, String fallback) {
        String value = System.getProperty(propertyName);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentName);
        }
        return value == null || value.isBlank() ? fallback : value;
    }
}
