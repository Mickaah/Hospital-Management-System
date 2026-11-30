package hospitalmanagementsystem.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DataBaseConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/doctor_accs?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private static boolean initialized = false;

    // Opens a connection; the tables are created/upgraded the first time this is called
    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
        ensureInitialized();
        return conn;
    }

    private static synchronized void ensureInitialized() {
        if (!initialized) {
            initialize();
        }
    }

    public static boolean initialize() {
        initialized = true;

        String patients = "CREATE TABLE IF NOT EXISTS patients ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "name VARCHAR(100) NOT NULL, "
                + "age INT NOT NULL, "
                + "gender VARCHAR(20), "
                + "medical_history TEXT)";

        String appointments = "CREATE TABLE IF NOT EXISTS appointments ("
                + "appointment_id INT AUTO_INCREMENT PRIMARY KEY, "
                + "patient_id INT NOT NULL, "
                + "patient_name VARCHAR(100), "
                + "patient_age INT, "
                + "patient_gender VARCHAR(20), "
                + "doctor_id INT DEFAULT 0, "
                + "doctor_name VARCHAR(100), "
                + "specialty VARCHAR(100), "
                + "medical_history TEXT, "
                + "concern TEXT, "
                + "appointment_date VARCHAR(50), "
                + "urgency_level VARCHAR(50), "
                + "status VARCHAR(20) DEFAULT 'WAITING', "
                + "treatment TEXT)";

        try (Connection conn = getConnection();
             Statement st = conn.createStatement()) {

            st.execute(patients);
            st.execute(appointments);

            // Upgrade an appointments table created by an older version (keeps your existing rows)
            addColumnIfMissing(conn, st, "appointments", "doctor_id", "INT DEFAULT 0");
            addColumnIfMissing(conn, st, "appointments", "status", "VARCHAR(20) DEFAULT 'WAITING'");
            addColumnIfMissing(conn, st, "appointments", "treatment", "TEXT");

            System.out.println("Connected to 'doctor_accs' database successfully!");
            System.out.println("Tables initialized successfully!");
            return true;

        } catch (SQLException e) {
            System.err.println("Database initialization failed: " + e.getMessage());
            return false;
        }
    }

    // Adds a column only if the table does not have it yet
    private static void addColumnIfMissing(Connection conn, Statement st, String table,
            String column, String definition) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(conn.getCatalog(), null, table, null)) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("COLUMN_NAME"))) {
                    return;
                }
            }
        }
        st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
    }
}