-- ==============================================================
-- NetPulse NOC - MySQL 8.0 Database Schema
-- RT/RW Net Monitoring: IP Ping, MikroTik ROS v7, OLT C-Data
-- ==============================================================

CREATE DATABASE IF NOT EXISTS netpulse_noc
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE netpulse_noc;

-- 1. Monitored IP Targets, MikroTik Routers, Access Points & Interfaces
CREATE TABLE IF NOT EXISTS devices (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  device_code VARCHAR(64) NOT NULL UNIQUE,
  name VARCHAR(120) NOT NULL,
  device_type ENUM('ROUTER_MIKROTIK', 'AP_WIRELESS', 'SWITCH', 'PPPOE_GATEWAY', 'SERVER', 'OLT_MGMT') NOT NULL DEFAULT 'AP_WIRELESS',
  ip_address VARCHAR(45) NOT NULL,
  location VARCHAR(160) NULL,
  mikrotik_interface VARCHAR(64) NULL COMMENT 'Optional ROS7 interface name to correlate',
  status ENUM('ONLINE', 'HIGH_LATENCY', 'DOWN', 'UNKNOWN') NOT NULL DEFAULT 'UNKNOWN',
  latency_ms DECIMAL(8, 2) NULL,
  packet_loss_pct DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
  consecutive_failures INT UNSIGNED NOT NULL DEFAULT 0,
  consecutive_successes INT UNSIGNED NOT NULL DEFAULT 0,
  uptime_24h_pct DECIMAL(5, 2) NOT NULL DEFAULT 100.00,
  last_checked_at DATETIME NULL,
  last_status_change_at DATETIME NULL,
  metadata_json JSON NULL,
  is_active TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_devices_status (status),
  INDEX idx_devices_type (device_type)
);

-- 2. C-Data OLT PON Ports
CREATE TABLE IF NOT EXISTS pon_ports (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  olt_name VARCHAR(80) NOT NULL,
  olt_ip VARCHAR(45) NOT NULL,
  port_index VARCHAR(32) NOT NULL,
  port_label VARCHAR(64) NOT NULL,
  oper_status ENUM('UP', 'DOWN', 'UNKNOWN') NOT NULL DEFAULT 'UNKNOWN',
  tx_power_dbm DECIMAL(6, 2) NULL,
  active_onu_count INT UNSIGNED NOT NULL DEFAULT 0,
  total_onu_count INT UNSIGNED NOT NULL DEFAULT 0,
  last_checked_at DATETIME NULL,
  UNIQUE KEY uq_olt_port (olt_ip, port_index)
);

-- 3. C-Data OLT ONU / ONT Devices
CREATE TABLE IF NOT EXISTS onu_devices (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  onu_code VARCHAR(64) NOT NULL UNIQUE,
  olt_name VARCHAR(80) NOT NULL,
  olt_ip VARCHAR(45) NOT NULL,
  pon_port VARCHAR(32) NOT NULL,
  onu_index VARCHAR(32) NOT NULL,
  customer_name VARCHAR(120) NOT NULL,
  pppoe_username VARCHAR(80) NULL,
  mac_address VARCHAR(32) NULL,
  status ENUM('ONLINE', 'OFFLINE', 'LOS', 'HIGH_ATTENUATION', 'UNKNOWN') NOT NULL DEFAULT 'UNKNOWN',
  rx_power_dbm DECIMAL(6, 2) NULL,
  tx_power_dbm DECIMAL(6, 2) NULL,
  distance_meters INT UNSIGNED NULL,
  consecutive_failures INT UNSIGNED NOT NULL DEFAULT 0,
  last_checked_at DATETIME NULL,
  last_status_change_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_onu_status (status),
  INDEX idx_onu_pon (pon_port)
);

-- 4. Incident History Log (Debounced Transitions: UP -> DOWN/LOS & RECOVERY)
CREATE TABLE IF NOT EXISTS incidents (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  target_type ENUM('DEVICE_IP', 'MIKROTIK_INTERFACE', 'PPPOE_SESSION', 'OLT_PON', 'OLT_ONU') NOT NULL,
  target_id VARCHAR(64) NOT NULL,
  device_name VARCHAR(150) NOT NULL,
  ip_or_pon VARCHAR(80) NOT NULL,
  severity ENUM('CRITICAL', 'WARNING') NOT NULL DEFAULT 'CRITICAL',
  incident_type ENUM('DOWN', 'LOS', 'HIGH_LATENCY', 'HIGH_ATTENUATION', 'INTERFACE_DOWN') NOT NULL,
  status ENUM('OPEN', 'RESOLVED') NOT NULL DEFAULT 'OPEN',
  started_at DATETIME NOT NULL,
  resolved_at DATETIME NULL,
  duration_seconds INT UNSIGNED NULL,
  failure_count_at_open INT UNSIGNED NOT NULL DEFAULT 2,
  technical_snapshot JSON NULL COMMENT 'Latency, Rx Power dBm, MikroTik interface/PPPoE counters',
  summary_message VARCHAR(500) NOT NULL,
  ai_analysis_text MEDIUMTEXT NULL,
  ai_analyzed_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_incidents_status (status),
  INDEX idx_incidents_started (started_at),
  INDEX idx_incidents_target (target_type, target_id)
);

-- 5. Poll Metrics History (used for 24h uptime & latency graphs)
CREATE TABLE IF NOT EXISTS poll_metrics (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  target_type ENUM('DEVICE_IP', 'OLT_ONU') NOT NULL,
  target_id VARCHAR(64) NOT NULL,
  is_up TINYINT(1) NOT NULL,
  latency_ms DECIMAL(8, 2) NULL,
  rx_power_dbm DECIMAL(6, 2) NULL,
  recorded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_metrics_time (recorded_at),
  INDEX idx_metrics_target (target_type, target_id, recorded_at)
);

-- Example initial targets (adjust IP addresses to match your RT/RW Net LAN/WireGuard topology)
INSERT IGNORE INTO devices (device_code, name, device_type, ip_address, location, mikrotik_interface, status)
VALUES
  ('rb5009-core', 'MikroTik RB5009 Core Gateway', 'ROUTER_MIKROTIK', '10.10.0.1', 'Server Rack Utama', 'ether1-isp', 'UNKNOWN'),
  ('olt-cdata-01', 'OLT C-Data FD1608S', 'OLT_MGMT', '10.10.0.10', 'Server Rack Utama', NULL, 'UNKNOWN'),
  ('ap-tower-utara', 'AP Sector Tower Utara (LHG)', 'AP_WIRELESS', '10.10.1.11', 'Tower Desa Utara', 'vlan10-utara', 'UNKNOWN'),
  ('ap-rw04-barat', 'AP Distribusi RW 04', 'AP_WIRELESS', '10.10.1.12', 'Pos RW 04', 'vlan20-rw04', 'UNKNOWN');
