# Hospital Management System

A Java 21 desktop Hospital Management System built with Java Swing, Maven, JDBC, and a MySQL-compatible database. The application manages patient records, doctor accounts, appointment scheduling, urgency-based waiting queues, and patient visit and treatment history.

This is an educational project. It is intended for demonstration with sample data and has not been security-audited or approved for use with real medical records.

## Features

### Patient management and front desk

- Register a new patient while booking an appointment.
- Verify an existing patient by Patient ID.
- Find registered patients by part of their name.
- Update a patient's name, age, gender, and medical history.
- Delete a patient when the patient has no appointment history. Deletion is blocked when appointments are associated with the patient so that visit records are preserved.
- Book appointments with a selected doctor, appointment date, urgency level, and visit-specific concern.
- Validate patient age and appointment date; appointments cannot be booked without selecting a doctor.
- Remove a selected waiting appointment using the **Remove Appt.** action.

The patient's **medical history** is part of the patient record. The **appointment concern** belongs to an individual visit and is stored with that appointment; it is not automatically reused as the concern for a later visit.

The current front-desk screen has separate **Delete Patient** and **Remove Appt.** actions: the former removes an eligible patient record, while the latter removes the selected appointment. The form layout was also aligned into two columns with a full-width appointment table and evenly sized action buttons.

### Doctor and account management

- Authenticate doctor and administrator accounts against the database.
- Add, update, search, display, and delete doctor accounts through the administrator screen.
- Restrict doctor-account management to accounts with the `ADMIN` role.
- Prevent a doctor account from being deleted when appointment records reference that doctor.
- Display the logged-in doctor's appointment list and allow appointment search and visit completion.

### Appointment scheduling and treatment history

- Store appointments with patient ID, doctor ID, appointment date, urgency, concern, status, and treatment notes.
- Maintain waiting appointments in a custom priority queue.
- Process the highest-urgency waiting appointment first.
- Mark a visit as completed and save its treatment notes.
- Keep completed appointment rows in the database so that patient history and reports can retrieve them.
- Search and refresh the appointment queue.

### Reports

- Generate an individual patient visit and treatment report.
- Show visit totals, completed and waiting counts, appointment concerns, doctors, urgency levels, statuses, and treatment notes.
- Generate a hospital summary with registered patient counts, waiting appointments, completed visits, and completed visits grouped by doctor and urgency.

### Patient self-service

The main menu includes a read-only patient service where a patient can enter a Patient ID to view upcoming appointment dates and doctor names. It does not display medical history or appointment concerns. This screen currently relies on the Patient ID alone; see the limitations section before using real personal or medical information.

## Technologies

- Java 21
- Java Swing
- Maven
- JDBC
- MySQL-compatible database (MySQL or a compatible MariaDB setup)
- MySQL Connector/J 8.4.0

## Project structure

```text
Hospital-Management-System/
├── database/
│   └── 01_admin.sql
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── com/mycompany/hospital_system/
│   │   │   │   └── HospitalSys.java        # Application entry point
│   │   │   └── hospitalmanagementsystem/
│   │   │       ├── GUI/                    # Swing screens
│   │   │       ├── database/               # JDBC, DAOs, DB config, password hashing
│   │   │       ├── dsa/                    # Custom data structures
│   │   │       ├── logic/                  # Managers and report generation
│   │   │       ├── model/                  # Patient, Doctor, Appointments
│   │   │       └── util/                   # Resource loading
│   │   └── resources/
│   │       └── hospitalmanagementsystem/GUI/Logo.png
├── pom.xml
└── README.md
```

### Main classes

| Area | Classes | Responsibility |
|---|---|---|
| GUI | `HospitalSysApp`, `Patienttab`, `DoctorAdminTab`, `Doctortab`, `Doctorhomepage`, `Appointmenttab`, `Appointmenthomepage` | Main menu, patient registration and booking, doctor administration, login, appointment queue, and doctor views |
| Models | `Patient`, `Doctor`, `Appointments` | Represent patient, doctor/account, and appointment data |
| Data access | `PatientDAO`, `DoctorDAO`, `AppointmentDAO` | Read and write records using JDBC and prepared statements |
| Logic | `PatientManager`, `DoctorManager`, `AppointmentManager`, `ReportManager` | Coordinate application operations and reports |
| Data structures | `PatientBST`, `PatientHashTable`, `AppointmentPriorityQueue`, `SystemDataStructures` | Organize and coordinate the custom data structures |
| Database/security | `DatabaseConfig`, `DataBaseConnection`, `PasswordHasher` | Database settings, connection/schema checks, and password hashing |

The appointment model class in this codebase is named `Appointments` (plural).

## Required database

The application expects a database named `hospital_db` with these tables:

- `accounts` — doctor and administrator accounts, including the `ROLE` column.
- `patients` — patient profile information.
- `appointments` — appointment snapshots, status, concern, urgency, and treatment notes.

The Java application checks that the three tables exist and that `accounts` has a `ROLE` column and a sufficiently wide `PASSWORD` column. It does not automatically create or alter tables during startup.

## Database setup

The updated project ZIP contains one SQL file: `database/01_admin.sql`. The previous README referenced separate `02_upgrade_existing_database.sql` and `03_integrity_checks.sql` files; those files are **not included** in this ZIP. The supplied `01_admin.sql` contains the schema setup, account-column compatibility steps, and diagnostic queries.

### Fresh installation

1. Install and start MySQL or a compatible MariaDB server.
2. Open phpMyAdmin or a MySQL client.
3. Import or execute `database/01_admin.sql`.
4. Confirm that the `hospital_db` database and the `accounts`, `patients`, and `appointments` tables were created.
5. Review the query results at the end of the SQL script. In particular, check for duplicate usernames, appointments without patient records, and appointments whose doctor IDs do not match an account.
6. Start the Java application after the database is available.

The SQL file creates the lower-case `hospital_db` database and the three tables. It also ensures that `accounts.PASSWORD` is `VARCHAR(255)`, adds `ROLE` if it is missing, identifies the existing admin account by username `admin` or specialty `Administrator`, conditionally adds a unique username index when there are no duplicate usernames, and seeds an `admin` account if one does not already exist.

### Existing project database

**Back up the database before running the SQL file against existing data.** The script uses `CREATE TABLE IF NOT EXISTS`, so it will not automatically add missing or renamed columns to an already-existing `patients` or `appointments` table. It does adjust the `accounts` password-column size and add `ROLE` when necessary. Compare your existing table columns with the definitions in `01_admin.sql` before running it. Resolve duplicate usernames if the script reports them; the unique username index is only added when there are no duplicates.

Do not assume the script can migrate every custom or older schema. If your existing `patients` or `appointments` tables differ from the supplied schema, adjust and test the migration on a backup copy first.

### Demo administrator account

For a fresh database, the SQL script seeds:

```text
Username: admin
Password: admin123
Role:     ADMIN
```

The initial seed password is plain text for first-run compatibility. After a successful login, the application upgrades a legacy plain-text or SHA-256 password value to the current PBKDF2 format. This demo credential must not be used for a real deployment.

## Database configuration

The default connection settings are:

```text
URL:      jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC
Username: root
Password: (empty)
```

You can override the defaults with environment variables:

```text
HMS_DB_URL=jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC
HMS_DB_USER=root
HMS_DB_PASSWORD=your-local-password
```

Or with Java system properties:

```text
-Dhms.db.url=jdbc:mysql://localhost:3306/hospital_db?useSSL=false&serverTimezone=UTC
-Dhms.db.user=root
-Dhms.db.password=your-local-password
```

Java system properties take precedence over environment variables. Do not commit real database passwords to source control. If your database has a different name, update the URL. The SQL file also contains the `hospital_db` name and must be adjusted if you choose a different database name.

## Build and run

### Using NetBeans

1. Install JDK 21 and Maven support in NetBeans.
2. Start the MySQL/MariaDB service and prepare the database.
3. Open the `Hospital-Management-System` folder as an existing Maven project.
4. Allow Maven to resolve the MySQL Connector/J dependency.
5. Confirm that the main class is `com.mycompany.hospital_system.HospitalSys`.
6. Use **Clean and Build**, then **Run Project**.

### Using Maven from a terminal

From the project root:

```bash
mvn clean package
```

The Maven compiler is configured for Java release 21. The application entry point is `com.mycompany.hospital_system.HospitalSys`.

## Data structures and algorithms

The project implements the three data structures required for the assignment using custom classes rather than relying on Java's built-in equivalents for the main operations.

### 1. Patient Binary Search Tree — `PatientBST`

- Stores patient records ordered by patient ID.
- Supports insertion, search, deletion, and in-order traversal.
- In-order traversal returns patients sorted by ID.
- Search, insertion, and deletion depend on the tree height: typically `O(log n)` when the tree is reasonably balanced, but `O(n)` in the worst case because this implementation is not self-balancing.

### 2. Patient Hash Table — `PatientHashTable`

- Maps a patient ID to its `Patient` object.
- Uses separate chaining to handle hash collisions.
- Resizes the bucket array when its load reaches 75%.
- Provides average `O(1)` lookup and verification; worst-case lookup can be `O(n)` if many keys collide.
- The Patient ID verification flow uses this hash table.

### 3. Appointment Priority Queue — `AppointmentPriorityQueue`

- Implements a custom binary heap.
- Higher numeric urgency values are processed first: `4 - Critical`, `3 - High`, `2 - Medium`, then `1 - Low`.
- When urgency values are equal, the lower appointment ID is prioritized first.
- Insert and process-next operations are `O(log n)`; peek is `O(1)`; removing a specified appointment requires a search and is `O(n)`.

`SystemDataStructures` coordinates the patient BST, patient hash table, and waiting-appointment priority queue and loads saved records from the database.

## Password handling and account roles

- New doctor account passwords are hashed using `PBKDF2WithHmacSHA256` with a random salt.
- Login supports older plain-text and SHA-256 password values for migration compatibility. After successful authentication, a legacy value is replaced with a PBKDF2 hash.
- Account roles are stored as `ADMIN` or `DOCTOR`.
- The doctor-management screen checks for the `ADMIN` role before granting access.

This does not replace a full security review. Do not use the application to store real patient or staff credentials.

## Manual verification checklist

No automated test suite is included in the current ZIP. Before a presentation, test the application manually with sample records:

- [ ] Database startup check succeeds and the three required tables are present.
- [ ] Administrator login succeeds and doctor-management access is restricted to the `ADMIN` role.
- [ ] Add, update, search, display, and delete test doctor accounts. Confirm that a doctor with appointment history cannot be deleted.
- [ ] Register a new patient and note the generated Patient ID.
- [ ] Verify the patient by ID and find the patient by part of their name.
- [ ] Update patient details and confirm that saved appointment patient snapshots are updated too.
- [ ] Confirm that a patient with appointment history cannot be deleted; test deletion only with a disposable patient who has no appointments.
- [ ] Try to book without selecting a doctor and confirm that the application rejects it.
- [ ] Create several appointments with different urgency levels and confirm that the priority queue processes the highest urgency first.
- [ ] Complete an appointment with treatment notes and confirm that the visit remains in the patient's report.
- [ ] Check the patient report and hospital summary.
- [ ] Restart the application and confirm that saved records remain available.

## Known limitations and cautions

- `appointments.appointment_date` is stored as `VARCHAR(50)`. The front-desk screen validates a date in `YYYY-MM-DD` format, but the application does not capture appointment start/end times or detect overlapping time slots.
- The patient self-service screen uses the Patient ID alone to look up appointment information. A Patient ID is not a second authentication factor and may be guessable. Do not use that feature with real patient data.
- The supplied SQL schema does not declare foreign-key constraints between appointments, patients, and accounts. The application/DAO layer checks history before deleting patients and doctors, but this is not equivalent to database-enforced referential integrity.
- The doctor's in-memory assigned-patient list is rebuilt from waiting appointments. Completed visit history is retained in the appointments table and used by reports.
- Some database operations run synchronously from Swing event handlers. A larger database may make the interface temporarily unresponsive; a production version should move long-running work to a background worker such as `SwingWorker`.
- The project has not been security-audited, load-tested, or validated for clinical use. Use synthetic demonstration data only.

## License and contribution

No license file or contribution policy is included in this project archive. Add one before redistributing the project as an open-source project.
