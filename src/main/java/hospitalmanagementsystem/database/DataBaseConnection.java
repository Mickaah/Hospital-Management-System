package hospitalmanagementsystem.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DataBaseConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/Hospital_db?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private static volatile boolean initialized = false;

    public static Connection getConnection() throws SQLException {
        if (!initialized) {
            initialize();
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static synchronized boolean initialize() {
        if (initialized) {
            return true;
        }

        String accounts = "CREATE TABLE IF NOT EXISTS accounts ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "NAME VARCHAR(100) NOT NULL, "
                + "SPEC VARCHAR(100) NOT NULL, "
                + "USERNAME VARCHAR(50) NOT NULL UNIQUE, "
                + "PASSWORD VARCHAR(64) NOT NULL)";

        String patients = "CREATE TABLE IF NOT EXISTS patients ("
                + "id INT AUTO_INCREMENT PRIMARY KEY, "
                + "name VARCHAR(100) NOT NULL, "
                + "age INT DEFAULT NULL, "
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

        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             Statement st = conn.createStatement()) {

            st.execute(accounts);
            st.execute(patients);
            st.execute(appointments);

            addColumnIfMissing(conn, st, "appointments", "doctor_id", "INT DEFAULT 0");
            addColumnIfMissing(conn, st, "appointments", "status", "VARCHAR(20) DEFAULT 'WAITING'");
            addColumnIfMissing(conn, st, "appointments", "treatment", "TEXT");

            addIndexIfMissing(conn, st, "appointments", "idx_appt_patient", "patient_id");
            addIndexIfMissing(conn, st, "appointments", "idx_appt_doctor", "doctor_id");
            addIndexIfMissing(conn, st, "appointments", "idx_appt_status", "status");

            initialized = true;
            System.out.println("Connected to 'doctor_accs' database successfully!");
            System.out.println("Tables initialized successfully!");
            return true;

        } catch (SQLException e) {
            initialized = false;
            System.err.println("Database initialization failed: " + e.getMessage());
            return false;
        }
    }

    private static void addColumnIfMissing(Connection conn, Statement st, String table,
            String column, String definition) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(conn.getCatalog(), null, table, column)) {
            if (rs.next()) {
                return;
            }
        }
        st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
    }

    private static void addIndexIfMissing(Connection conn, Statement st, String table,
            String indexName, String column) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getIndexInfo(conn.getCatalog(), null, table, false, false)) {
            while (rs.next()) {
                if (indexName.equalsIgnoreCase(rs.getString("INDEX_NAME"))) {
                    return;
                }
            }
        }
        st.execute("CREATE INDEX " + indexName + " ON " + table + " (" + column + ")");
    }
}