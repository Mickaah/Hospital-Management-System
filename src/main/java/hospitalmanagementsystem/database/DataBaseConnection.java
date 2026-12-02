package hospitalmanagementsystem.database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class DataBaseConnection {

    private static final Logger LOGGER = Logger.getLogger(DataBaseConnection.class.getName());
    private static final String[] REQUIRED_TABLES = {"accounts", "patients", "appointments"};

    private DataBaseConnection() {
    }

    /** Opens a new connection. The caller must close it with try-with-resources. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                DatabaseConfig.getUrl(),
                DatabaseConfig.getUser(),
                DatabaseConfig.getPassword()
        );
    }

    /**
     * Checks that MySQL is reachable and that the imported database contains
     * the tables this application requires. It deliberately does not create,
     * alter, or delete tables automatically.
     */
    public static boolean initialize() {
        try (Connection connection = getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            List<String> missingTables = new ArrayList<>();

            for (String requiredTable : REQUIRED_TABLES) {
                if (!tableExists(metadata, connection.getCatalog(), requiredTable)) {
                    missingTables.add(requiredTable);
                }
            }

            if (!missingTables.isEmpty()) {
                LOGGER.severe("Missing database tables: " + String.join(", ", missingTables)
                        + ". Import database/01_admin.sql or check the configured database name.");
                return false;
            }

            int passwordColumnSize = getColumnSize(metadata, connection.getCatalog(), "accounts", "PASSWORD");
            if (!columnExists(metadata, connection.getCatalog(), "accounts", "ROLE")
                    || passwordColumnSize < 128) {
                LOGGER.severe("The accounts table is using an older schema. Run database/02_upgrade_existing_database.sql first.");
                return false;
            }

            LOGGER.info("Database connection, tables, and required account columns verified.");
            return true;

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE,
                    "Database check failed. Check the MySQL service, database name, username, and password.", e);
            return false;
        }
    }

    private static boolean columnExists(DatabaseMetaData metadata, String catalog,
            String tableName, String columnName) throws SQLException {
        try (ResultSet columns = metadata.getColumns(catalog, null, "%", "%")) {
            while (columns.next()) {
                String foundTable = columns.getString("TABLE_NAME");
                String foundColumn = columns.getString("COLUMN_NAME");
                if (foundTable != null && foundColumn != null
                        && foundTable.equalsIgnoreCase(tableName)
                        && foundColumn.equalsIgnoreCase(columnName)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int getColumnSize(DatabaseMetaData metadata, String catalog,
            String tableName, String columnName) throws SQLException {
        try (ResultSet columns = metadata.getColumns(catalog, null, "%", "%")) {
            while (columns.next()) {
                String foundTable = columns.getString("TABLE_NAME");
                String foundColumn = columns.getString("COLUMN_NAME");
                if (foundTable != null && foundColumn != null
                        && foundTable.equalsIgnoreCase(tableName)
                        && foundColumn.equalsIgnoreCase(columnName)) {
                    return columns.getInt("COLUMN_SIZE");
                }
            }
        }
        return 0;
    }

    private static boolean tableExists(DatabaseMetaData metadata, String catalog, String tableName)
            throws SQLException {
        try (ResultSet tables = metadata.getTables(catalog, null, "%", new String[]{"TABLE"})) {
            while (tables.next()) {
                String foundName = tables.getString("TABLE_NAME");
                if (foundName != null && foundName.toLowerCase(Locale.ROOT)
                        .equals(tableName.toLowerCase(Locale.ROOT))) {
                    return true;
                }
            }
        }
        return false;
    }
}
