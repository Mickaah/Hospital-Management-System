# Hospital Management System

A Java 21 desktop Hospital Management System built with Swing, Maven, JDBC, and MariaDB/MySQL. The application manages doctor accounts, patient records, appointments, waiting-queue priority, and visit history.

## Technologies

- Java 21
- Java Swing
- Maven
- JDBC
- MariaDB 10.11 / MySQL-compatible database
- MySQL Connector/J 8.4.0

## Project structure

```text
src/main/java/
  com/mycompany/hospital_system/
    HospitalSys.java
  hospitalmanagementsystem/
    GUI/          Swing screens
    database/     Database connection and DAO classes
    dsa/          Patient BST, patient hash table, appointment priority queue
    logic/        Application managers
    model/        Doctor, Patient, Appointments
    util/         Classpath asset loading
src/main/resources/
  hospitalmanagementsystem/GUI/Logo.png
database/
  01_admin.sql
  02_upgrade_existing_database.sql
  03_integrity_checks.sql
```

## Important database instructions

**Back up your current database before running any SQL migration.** The project code does not automatically create or alter tables anymore. Import the SQL scripts deliberately so the app does not silently change a working database.

### Existing database (recommended for the current team project)

Your supplied phpMyAdmin export uses the database name `hospital_db` and has `accounts`, `patients`, and `appointments`. Its `accounts` table does not yet include a `ROLE` column and its password column is only 64 characters wide.

1. In phpMyAdmin, export `hospital_db` as a backup.
2. Select the existing `hospital_db` database.
3. Run `database/02_upgrade_existing_database.sql`.
4. Check the duplicate-username query in the script. If it returns any rows, resolve the duplicates before creating the unique username index, then run the migration again.
5. Run `database/03_integrity_checks.sql` and review any returned orphan or duplicate rows.
6. Do not import `database/01_admin.sql` over an existing database. That file is for a fresh installation.

The migration preserves existing account rows. Existing plain-text and legacy SHA-256 passwords are still verified for a successful login, then upgraded to salted PBKDF2 hashes. The existing admin row is marked as `ROLE = 'ADMIN'` when its username is `admin` or its specialty is `Administrator`.

### Fresh installation

For a new empty database only, import `database/01_admin.sql`. It creates the lower-case `hospital_db` database and all three application tables with the updated schema.

The seeded demo login is `admin` / `admin123`. Change that password before using the system with any real information. The first successful login upgrades the stored password format, but it does not change the password itself.

## Database configuration

The default connection is:

```text
jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC
username: root
password: (empty)
```

For a different database name or credentials, configure environment variables:

```text
HMS_DB_URL=jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC
HMS_DB_USER=root
HMS_DB_PASSWORD=your-local-password
```

Or pass JVM properties to the application:

```text
-Dhms.db.url=jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC
-Dhms.db.user=root
-Dhms.db.password=your-local-password
```

Do not commit real database passwords to GitHub. The database name is now lower-case to match your phpMyAdmin export. If your server treats database names as case-sensitive and your existing database is named `Hospital_db`, set `HMS_DB_URL` to use that exact name.

## Build and run

1. Start MariaDB/MySQL.
2. Import or migrate the database as described above.
3. Open the Maven project in NetBeans.
4. Confirm the run configuration uses `com.mycompany.hospital_system.HospitalSys` as the main class.
5. Build and run the project.

The Maven compiler plugin is pinned and configured for Java 21. Maven is required to resolve the MySQL Connector/J dependency.

## Improvements applied in this revision

- Centralized database URL, username, and password configuration.
- Database startup validation checks required tables and the upgraded account schema; it no longer runs automatic `CREATE TABLE` or `ALTER TABLE` statements.
- Explicit doctor/admin roles. Admin accounts are no longer counted as doctors, and the admin login mode checks the account role.
- PBKDF2 password hashing with a unique random salt for new passwords.
- Backward-compatible login for existing plain-text and SHA-256 password records, followed by automatic password-hash upgrade after successful authentication.
- Doctor loading uses a temporary list so a failed database read does not clear an existing in-memory doctor list.
- Patient updates and appointment patient-snapshot updates now run in one transaction. Editing a patient with no appointments is treated as a valid update.
- Patient and doctor deletion checks appointment history in the database, not only the in-memory waiting queue.
- A newly created patient record is cleaned up if the first appointment cannot be saved.
- Database loading retries on later access if MySQL was unavailable during the first startup attempt.
- The logo is loaded from the classpath (`src/main/resources`) so it can be found after packaging into a JAR.
- SQL scripts for migration and integrity checks are included.

## Important limitations still to address

- `appointments.appointment_date` remains `VARCHAR(50)` to preserve compatibility with existing data. The current UI records a date, not a start/end time, so the system cannot yet detect overlapping appointment time slots. A future migration should introduce explicit `DATE` / `TIME` or `DATETIME` fields after existing values are audited.
- The patient self-service screen currently uses a short Patient ID as its only verification. Do not use real patient records until a second authentication factor (such as a patient PIN) is implemented; a short ID can be guessed.
- The current `ROLE` model distinguishes `ADMIN` and `DOCTOR`. A more complete deployment should also define staff/front-desk permissions and enforce permissions in the service layer, not only in the Swing navigation.
- Database operations are still performed synchronously by some Swing event handlers. For larger datasets, move long-running queries into `SwingWorker` so the UI does not freeze.
- This is a student project and has not been security-audited or validated for use with real medical records.

## Validation performed for this revision

- All Java source files compiled successfully with `javac` from JDK 21.
- The password hasher was manually checked for PBKDF2 success/failure and legacy plain-text/SHA-256 verification.
- A live MariaDB/phpMyAdmin integration test was not possible in this environment. Run the migration against a backup copy of your database and test the GUI locally before replacing your current project.
