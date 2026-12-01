-- phpMyAdmin SQL Dump
-- version 5.2.3
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 01, 2026 at 01:57 AM
-- Server version: 10.11.16-MariaDB
-- PHP Version: 8.5.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `doctor_accs`
--

-- --------------------------------------------------------

--
-- Table structure for table `accounts`
--

CREATE TABLE `accounts` (
  `id` int(11) NOT NULL,
  `NAME` varchar(100) NOT NULL,
  `SPEC` varchar(100) NOT NULL,
  `USERNAME` varchar(50) NOT NULL,
  `PASSWORD` varchar(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `accounts`
--

INSERT INTO `accounts` (`id`, `NAME`, `SPEC`, `USERNAME`, `PASSWORD`) VALUES
(1, 'Tambis', 'Cardiology', 'tambis', 'tambis123'),
(2, 'Tumampo', 'Pediatric', 'tumampo', 'tumampo123'),
(3, 'Almazan', 'General Medicine', 'almazan', 'almazan123'),
(4, 'Guce', 'Neurology', 'guce', 'guce123'),
(5, 'Magpili', 'Dermatology', 'magpili', 'magpili123'),
(7, 'sarmiento', 'sports medicine physician', 'sarmiento', 'sarmiento123');

-- --------------------------------------------------------

--
-- Table structure for table `appointments`
--

CREATE TABLE `appointments` (
  `appointment_id` int(11) NOT NULL,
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
  `treatment` text DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `appointments`
--

INSERT INTO `appointments` (`appointment_id`, `patient_id`, `patient_name`, `patient_age`, `patient_gender`, `doctor_name`, `specialty`, `medical_history`, `concern`, `appointment_date`, `urgency_level`, `doctor_id`, `status`, `treatment`) VALUES
(18, 70047, 'Janel', 23, 'female', 'Dr. Magpili (Dermatology)', 'Dermatology', 'chickenpox', 'itchy skins', '2026-12-01', '1 - Low', 5, 'WAITING', NULL),
(19, 25679, 'Shakira', 24, 'female', 'Dr. Almazan (General Medicine)', 'General Medicine', 'Extreme Headache', 'dizziness', '2026-12-02', '1 - Low', 3, 'WAITING', NULL),
(20, 65806, 'Maria', 21, 'female', 'Dr. Tambis (Cardiology)', 'Cardiology', 'asthma', 'shortness of breath', '2026-12-03', '2 - Medium', 1, 'DONE', 'drink enough water and rest more'),
(21, 43210, 'Bruno', 30, 'male', 'Dr. Guce (Neurology)', 'Neurology', 'Numbness to arm', 'can\'t move right arm', '2026-12-04', '2 - Medium', 4, 'WAITING', NULL);

-- --------------------------------------------------------

--
-- Table structure for table `patients`
--

CREATE TABLE `patients` (
  `id` int(11) NOT NULL,
  `name` varchar(100) NOT NULL,
  `age` int(11) DEFAULT NULL,
  `gender` varchar(20) DEFAULT NULL,
  `medical_history` text DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

--
-- Dumping data for table `patients`
--

INSERT INTO `patients` (`id`, `name`, `age`, `gender`, `medical_history`) VALUES
(25679, 'Shakira', 24, 'female', 'Extreme Headache'),
(43210, 'Bruno', 30, 'male', 'Numbness to arm'),
(65806, 'Maria', 21, 'female', 'asthma'),
(70047, 'Janel', 23, 'female', 'chickenpox');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `accounts`
--
ALTER TABLE `accounts`
  ADD PRIMARY KEY (`id`);

--
-- Indexes for table `appointments`
--
ALTER TABLE `appointments`
  ADD PRIMARY KEY (`appointment_id`);

--
-- Indexes for table `patients`
--
ALTER TABLE `patients`
  ADD PRIMARY KEY (`id`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `accounts`
--
ALTER TABLE `accounts`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=8;

--
-- AUTO_INCREMENT for table `appointments`
--
ALTER TABLE `appointments`
  MODIFY `appointment_id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=22;

--
-- AUTO_INCREMENT for table `patients`
--
ALTER TABLE `patients`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=95081;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
