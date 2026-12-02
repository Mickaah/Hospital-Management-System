

CREATE DATABASE IF NOT EXISTS `hospital_db`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE `hospital_db`;



CREATE TABLE IF NOT EXISTS `accounts` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `NAME` varchar(100) NOT NULL,
  `SPEC` varchar(100) NOT NULL,
  `USERNAME` varchar(50) NOT NULL,
  `PASSWORD` varchar(255) NOT NULL,
  `ROLE` varchar(20) NOT NULL DEFAULT 'DOCTOR',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_accounts_username` (`USERNAME`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `patients` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `age` int(11) DEFAULT NULL,
  `gender` varchar(20) DEFAULT NULL,
  `medical_history` text DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS `appointments` (
  `appointment_id` int(11) NOT NULL AUTO_INCREMENT,
  `patient_id` int(11) NOT NULL,
  `patient_name` varchar(100) DEFAULT NULL,
  `patient_age` int(11) DEFAULT NULL,
  `patient_gender` varchar(20) DEFAULT NULL,
  `doctor_name` varchar(100) DEFAULT NULL,
  `specialty` varchar(100) DEFAULT NULL,
  `medical_history` text DEFAULT NULL,
  `concern` text DEFAULT NULL,
  `appointment_date` varchar(50) DEFAULT NULL,
  `urgency_level` varchar(50) DEFAULT NULL,
  `doctor_id` int(11) DEFAULT 0,
  `status` varchar(20) DEFAULT 'WAITING',
  `treatment` text DEFAULT NULL,
  PRIMARY KEY (`appointment_id`),
  KEY `idx_appt_patient` (`patient_id`),
  KEY `idx_appt_doctor` (`doctor_id`),
  KEY `idx_appt_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;



-- PBKDF2 password hashes need more than the old varchar(64) field.
ALTER TABLE `accounts`
  MODIFY `PASSWORD` varchar(255) NOT NULL;

-- Add ROLE only when it does not already exist.
SET @has_role_column := (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'accounts'
    AND column_name = 'ROLE'
);

SET @role_column_sql := IF(
  @has_role_column = 0,
  'ALTER TABLE `accounts` ADD COLUMN `ROLE` varchar(20) NOT NULL DEFAULT ''DOCTOR'' AFTER `PASSWORD`',
  'SELECT ''ROLE column already exists'' AS `message`'
);

PREPARE role_column_statement FROM @role_column_sql;
EXECUTE role_column_statement;
DEALLOCATE PREPARE role_column_statement;

-- Existing administrator accounts are assigned the ADMIN role.
-- Other accounts retain the default DOCTOR role.
UPDATE `accounts`
SET `ROLE` = 'ADMIN'
WHERE LOWER(`USERNAME`) = 'admin'
   OR LOWER(`SPEC`) = 'administrator';



SELECT `USERNAME`, COUNT(*) AS `duplicate_count`
FROM `accounts`
GROUP BY `USERNAME`
HAVING COUNT(*) > 1;

SET @duplicate_username_groups := (
  SELECT COUNT(*)
  FROM (
    SELECT `USERNAME`
    FROM `accounts`
    GROUP BY `USERNAME`
    HAVING COUNT(*) > 1
  ) AS duplicate_usernames
);

-- Detect a single-column unique index on USERNAME, regardless of its name.
SET @has_unique_username_index := (
  SELECT COUNT(*)
  FROM (
    SELECT `index_name`
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'accounts'
      AND non_unique = 0
    GROUP BY `index_name`
    HAVING COUNT(*) = 1
       AND MAX(`column_name`) = 'USERNAME'
  ) AS unique_username_indexes
);

SET @username_index_sql := CASE
  WHEN @has_unique_username_index > 0 THEN
    'SELECT ''A unique username index already exists'' AS `message`'
  WHEN @duplicate_username_groups = 0 THEN
    'ALTER TABLE `accounts` ADD UNIQUE KEY `uq_accounts_username` (`USERNAME`)'
  ELSE
    'SELECT ''WARNING: Duplicate usernames exist. Resolve them, then run this script again to add the unique username index.'' AS `message`'
END;

PREPARE username_index_statement FROM @username_index_sql;
EXECUTE username_index_statement;
DEALLOCATE PREPARE username_index_statement;



INSERT INTO `accounts` (`NAME`, `SPEC`, `USERNAME`, `PASSWORD`, `ROLE`)
SELECT 'Admin', 'Administrator', 'admin', 'admin123', 'ADMIN'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1
  FROM `accounts`
  WHERE LOWER(`USERNAME`) = 'admin'
);


-- Duplicate usernames should return no rows.
SELECT `USERNAME`, COUNT(*) AS `duplicate_count`
FROM `accounts`
GROUP BY `USERNAME`
HAVING COUNT(*) > 1;

-- Appointments whose patient record is missing.
SELECT a.`appointment_id`, a.`patient_id`, a.`patient_name`
FROM `appointments` a
LEFT JOIN `patients` p ON p.`id` = a.`patient_id`
WHERE p.`id` IS NULL;

-- Appointments whose doctor account is missing (doctor_id 0 is unassigned).
SELECT a.`appointment_id`, a.`doctor_id`, a.`doctor_name`
FROM `appointments` a
LEFT JOIN `accounts` d ON d.`id` = a.`doctor_id`
WHERE a.`doctor_id` > 0
  AND d.`id` IS NULL;

-- Appointment counts grouped by status.
SELECT COALESCE(`status`, 'NULL') AS `status`, COUNT(*) AS `total`
FROM `appointments`
GROUP BY `status`
ORDER BY `status`;
