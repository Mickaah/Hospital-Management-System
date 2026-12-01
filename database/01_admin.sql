CREATE DATABASE IF NOT EXISTS `doctor_accs`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE `doctor_accs`;

CREATE TABLE IF NOT EXISTS `accounts` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `NAME` varchar(100) NOT NULL,
  `SPEC` varchar(100) NOT NULL,
  `USERNAME` varchar(50) NOT NULL UNIQUE,
  `PASSWORD` varchar(64) NOT NULL,
  PRIMARY KEY (`id`)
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

-- Default admin account: username = admin, password = admin123 (SHA-256)
INSERT IGNORE INTO `accounts` (`NAME`, `SPEC`, `USERNAME`, `PASSWORD`) VALUES
('Admin', 'Administrator', 'admin', 'admin123');