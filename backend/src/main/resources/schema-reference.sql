-- Reference DDL for MySQL 8 (matches docs/DATABASE_SCHEMA.md)
-- Synthetic hackathon schema: metro_intelligence

CREATE DATABASE IF NOT EXISTS metro_intelligence
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE metro_intelligence;

CREATE TABLE IF NOT EXISTS metro_lines (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(16) NOT NULL UNIQUE,
  name VARCHAR(60) NOT NULL,
  color_hex VARCHAR(7) NOT NULL,
  base_headway_min DECIMAL(5,2) NOT NULL,
  min_headway_min DECIMAL(5,2) NOT NULL,
  max_headway_min DECIMAL(5,2) NOT NULL,
  round_trip_min DECIMAL(6,2) NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS stations (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  line_id BIGINT NOT NULL,
  station_code VARCHAR(16) NOT NULL UNIQUE,
  name VARCHAR(80) NOT NULL,
  sequence_order INT NOT NULL,
  platform_capacity INT NOT NULL CHECK (platform_capacity > 0),
  base_arrival_rate DECIMAL(6,2) NOT NULL,
  is_interchange BOOLEAN NOT NULL DEFAULT FALSE,
  interchange_group VARCHAR(32) NULL,
  map_x INT NOT NULL,
  map_y INT NOT NULL,
  UNIQUE KEY uq_station_line_seq (line_id, sequence_order),
  CONSTRAINT fk_stations_line FOREIGN KEY (line_id) REFERENCES metro_lines(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS route_connections (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  line_id BIGINT NULL,
  from_station_id BIGINT NOT NULL,
  to_station_id BIGINT NOT NULL,
  connection_type VARCHAR(16) NOT NULL,
  travel_time_min DECIMAL(5,2) NOT NULL CHECK (travel_time_min > 0),
  distance_km DECIMAL(6,2) NOT NULL DEFAULT 1.80,
  is_blocked BOOLEAN NOT NULL DEFAULT FALSE,
  UNIQUE KEY uq_route_edge (from_station_id, to_station_id, connection_type),
  CONSTRAINT fk_route_line FOREIGN KEY (line_id) REFERENCES metro_lines(id),
  CONSTRAINT fk_route_from FOREIGN KEY (from_station_id) REFERENCES stations(id),
  CONSTRAINT fk_route_to FOREIGN KEY (to_station_id) REFERENCES stations(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS trains (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  train_code VARCHAR(16) NOT NULL UNIQUE,
  line_id BIGINT NOT NULL,
  capacity INT NOT NULL CHECK (capacity > 0),
  is_standby BOOLEAN NOT NULL DEFAULT FALSE,
  default_status VARCHAR(20) NOT NULL,
  base_mileage_km DECIMAL(10,2) NOT NULL DEFAULT 0,
  base_hours_since_maint DECIMAL(8,2) NOT NULL DEFAULT 0,
  CONSTRAINT fk_trains_line FOREIGN KEY (line_id) REFERENCES metro_lines(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS simulation_runs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  scenario VARCHAR(24) NOT NULL,
  status VARCHAR(20) NOT NULL,
  current_tick INT NOT NULL DEFAULT 0,
  sim_start_time VARCHAR(5) NOT NULL DEFAULT '08:00',
  sim_clock_time VARCHAR(5) NOT NULL DEFAULT '08:00',
  blue_headway_min DECIMAL(5,2) NOT NULL,
  red_headway_min DECIMAL(5,2) NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS simulation_states (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  tick INT NOT NULL,
  sim_clock_time VARCHAR(5) NOT NULL,
  scenario VARCHAR(24) NOT NULL,
  avg_wait_time_min DECIMAL(6,2) NOT NULL,
  max_train_load_pct DECIMAL(6,2) NOT NULL,
  avg_train_load_pct DECIMAL(6,2) NOT NULL,
  avg_crowding_pct DECIMAL(6,2) NOT NULL,
  total_waiting_passengers INT NOT NULL,
  denied_boardings_tick INT NOT NULL,
  denied_boardings_total INT NOT NULL,
  active_disruptions INT NOT NULL DEFAULT 0,
  high_risk_trains INT NOT NULL DEFAULT 0,
  optimization_applied BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  UNIQUE KEY uq_sim_states_run_tick (run_id, tick),
  INDEX idx_sim_states_run_tick (run_id, tick),
  CONSTRAINT fk_sim_states_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS train_positions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  train_id BIGINT NOT NULL,
  tick INT NOT NULL,
  current_station_id BIGINT NOT NULL,
  next_station_id BIGINT NULL,
  direction VARCHAR(10) NOT NULL,
  progress_pct DECIMAL(5,2) NOT NULL DEFAULT 0,
  onboard_passengers INT NOT NULL DEFAULT 0,
  load_factor_pct DECIMAL(6,2) NOT NULL DEFAULT 0,
  delay_min DECIMAL(5,2) NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL,
  dwell_remaining_ticks INT NOT NULL DEFAULT 0,
  UNIQUE KEY uq_train_pos_run_train_tick (run_id, train_id, tick),
  INDEX idx_train_pos_run_tick (run_id, tick),
  CONSTRAINT fk_tp_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id),
  CONSTRAINT fk_tp_train FOREIGN KEY (train_id) REFERENCES trains(id),
  CONSTRAINT fk_tp_curr_station FOREIGN KEY (current_station_id) REFERENCES stations(id),
  CONSTRAINT fk_tp_next_station FOREIGN KEY (next_station_id) REFERENCES stations(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS passenger_queues (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  station_id BIGINT NOT NULL,
  tick INT NOT NULL,
  waiting_passengers INT NOT NULL DEFAULT 0,
  arrived_this_tick INT NOT NULL DEFAULT 0,
  boarded_this_tick INT NOT NULL DEFAULT 0,
  alighted_this_tick INT NOT NULL DEFAULT 0,
  denied_boardings INT NOT NULL DEFAULT 0,
  crowding_pct DECIMAL(6,2) NOT NULL DEFAULT 0,
  avg_wait_min DECIMAL(6,2) NOT NULL DEFAULT 0,
  UNIQUE KEY uq_pq_run_station_tick (run_id, station_id, tick),
  INDEX idx_pq_run_tick (run_id, tick),
  CONSTRAINT fk_pq_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id),
  CONSTRAINT fk_pq_station FOREIGN KEY (station_id) REFERENCES stations(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS passenger_events (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  station_id BIGINT NOT NULL,
  train_id BIGINT NULL,
  tick INT NOT NULL,
  event_type VARCHAR(24) NOT NULL,
  passenger_count INT NOT NULL CHECK (passenger_count > 0),
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  INDEX idx_pe_run_tick (run_id, tick),
  CONSTRAINT fk_pe_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id),
  CONSTRAINT fk_pe_station FOREIGN KEY (station_id) REFERENCES stations(id),
  CONSTRAINT fk_pe_train FOREIGN KEY (train_id) REFERENCES trains(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS train_telemetry (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  train_id BIGINT NOT NULL,
  tick INT NOT NULL,
  motor_temp_c DECIMAL(6,2) NOT NULL,
  brake_pressure_bar DECIMAL(5,2) NOT NULL,
  vibration_mm_s DECIMAL(5,2) NOT NULL,
  door_fault_count INT NOT NULL DEFAULT 0,
  mileage_km DECIMAL(10,2) NOT NULL,
  hours_since_maintenance DECIMAL(8,2) NOT NULL,
  recorded_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  INDEX idx_telemetry_run_train_tick (run_id, train_id, tick),
  CONSTRAINT fk_tel_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id),
  CONSTRAINT fk_tel_train FOREIGN KEY (train_id) REFERENCES trains(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS failure_predictions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  train_id BIGINT NOT NULL,
  telemetry_id BIGINT NOT NULL,
  tick INT NOT NULL,
  failure_probability DECIMAL(5,4) NOT NULL,
  risk_level VARCHAR(10) NOT NULL,
  model_source VARCHAR(20) NOT NULL,
  model_version VARCHAR(32) NOT NULL,
  top_factors_json JSON NULL,
  predicted_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  INDEX idx_pred_run_tick (run_id, tick),
  CONSTRAINT fk_fp_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id),
  CONSTRAINT fk_fp_train FOREIGN KEY (train_id) REFERENCES trains(id),
  CONSTRAINT fk_fp_telemetry FOREIGN KEY (telemetry_id) REFERENCES train_telemetry(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS disruptions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  disruption_type VARCHAR(24) NOT NULL,
  severity VARCHAR(10) NOT NULL,
  train_id BIGINT NULL,
  station_id BIGINT NULL,
  tick_started INT NOT NULL,
  tick_resolved INT NULL,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  description VARCHAR(255) NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  INDEX idx_disruptions_run_active (run_id, is_active),
  CONSTRAINT fk_dis_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id),
  CONSTRAINT fk_dis_train FOREIGN KEY (train_id) REFERENCES trains(id),
  CONSTRAINT fk_dis_station FOREIGN KEY (station_id) REFERENCES stations(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS alerts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  tick INT NOT NULL,
  alert_type VARCHAR(28) NOT NULL,
  severity VARCHAR(10) NOT NULL,
  entity_type VARCHAR(16) NOT NULL,
  entity_ref VARCHAR(40) NOT NULL,
  message VARCHAR(255) NOT NULL,
  acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  INDEX idx_alerts_run_ack (run_id, acknowledged, tick),
  CONSTRAINT fk_alerts_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS optimization_results (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  run_id BIGINT NOT NULL,
  line_id BIGINT NOT NULL,
  tick INT NOT NULL,
  status VARCHAR(16) NOT NULL,
  trigger_reason VARCHAR(64) NOT NULL,
  current_headway_min DECIMAL(5,2) NOT NULL,
  recommended_headway_min DECIMAL(5,2) NOT NULL,
  standby_trains_to_deploy INT NOT NULL DEFAULT 0,
  cost_score_before DECIMAL(10,3) NOT NULL,
  cost_score_after DECIMAL(10,3) NOT NULL,
  before_avg_wait_min DECIMAL(6,2) NOT NULL,
  after_avg_wait_min DECIMAL(6,2) NOT NULL,
  before_max_load_pct DECIMAL(6,2) NOT NULL,
  after_max_load_pct DECIMAL(6,2) NOT NULL,
  before_denied_boardings INT NOT NULL,
  after_denied_boardings INT NOT NULL,
  action_summary VARCHAR(255) NOT NULL,
  rationale_json JSON NULL,
  applied_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  INDEX idx_opt_run_status (run_id, status),
  CONSTRAINT fk_opt_run FOREIGN KEY (run_id) REFERENCES simulation_runs(id),
  CONSTRAINT fk_opt_line FOREIGN KEY (line_id) REFERENCES metro_lines(id)
) ENGINE=InnoDB;
