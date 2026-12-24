# Database Schema — MySQL 8 (`metro_intelligence`)

> **Engine:** MySQL 8.0 (`InnoDB`, `utf8mb4_unicode_ci`)
> **ORM:** Hibernate ORM / Spring Data JPA
> **Convention:** `snake_case` table and column names, `BIGINT AUTO_INCREMENT` surrogate primary keys, UTC `DATETIME(3)` timestamps.
> **Scope:** 14 focused tables implementable in under 1 hour with JPA entities.

---

## 1. Entity-Relationship Diagram (Mermaid)

```mermaid
erDiagram
    metro_lines ||--o{ stations : contains
    metro_lines ||--o{ trains : owns
    metro_lines ||--o{ route_connections : includes
    metro_lines ||--o{ optimization_results : optimizes

    stations ||--o{ route_connections : "from_station"
    stations ||--o{ route_connections : "to_station"
    stations ||--o{ train_positions : hosts
    stations ||--o{ passenger_queues : tracks
    stations ||--o{ passenger_events : logs
    stations ||--o{ disruptions : impacts

    simulation_runs ||--o{ simulation_states : records
    simulation_runs ||--o{ train_positions : snapshots
    simulation_runs ||--o{ passenger_queues : snapshots
    simulation_runs ||--o{ passenger_events : records
    simulation_runs ||--o{ train_telemetry : captures
    simulation_runs ||--o{ failure_predictions : evaluates
    simulation_runs ||--o{ disruptions : contains
    simulation_runs ||--o{ alerts : raises
    simulation_runs ||--o{ optimization_results : generates

    trains ||--o{ train_positions : positioned_at
    trains ||--o{ train_telemetry : emits
    trains ||--o{ failure_predictions : assessed_by
    trains ||--o{ disruptions : affected_by
    trains ||--o{ passenger_events : boards

    train_telemetry ||--o{ failure_predictions : feeds
```

---

## 2. Table Specifications (14 Tables)

### A. Static Network Topology (Seeded Once at Startup)

#### 1. `metro_lines`
| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Internal identifier |
| `code` | `VARCHAR(16)` | `NOT NULL`, `UNIQUE` | `BLUE`, `RED` |
| `name` | `VARCHAR(60)` | `NOT NULL` | e.g., `Blue Line` |
| `color_hex` | `VARCHAR(7)` | `NOT NULL` | e.g., `#2563EB` |
| `base_headway_min` | `DECIMAL(5,2)` | `NOT NULL` | Demo default `6.00` |
| `min_headway_min` | `DECIMAL(5,2)` | `NOT NULL` | Safety floor `2.00` |
| `max_headway_min` | `DECIMAL(5,2)` | `NOT NULL` | Service ceiling `10.00` |
| `round_trip_min` | `DECIMAL(6,2)` | `NOT NULL` | Full cycle minutes |
| `created_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Seed timestamp |

#### 2. `stations`
| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Internal identifier |
| `line_id` | `BIGINT` | `FK -> metro_lines(id)`, `NOT NULL` | Owning line |
| `station_code` | `VARCHAR(16)` | `NOT NULL`, `UNIQUE` | e.g., `BL-01`, `RD-03` |
| `name` | `VARCHAR(80)` | `NOT NULL` | Synthetic station name |
| `sequence_order` | `INT` | `NOT NULL` | `1..6` along line |
| `platform_capacity` | `INT` | `NOT NULL`, `CHECK (> 0)` | e.g., `250` or `400` |
| `base_arrival_rate` | `DECIMAL(6,2)` | `NOT NULL` | Normal pax/min |
| `is_interchange` | `BOOLEAN` | `NOT NULL`, `DEFAULT FALSE` | True for hubs |
| `interchange_group` | `VARCHAR(32)` | `NULL` | Shared hub ID (`HUB_CENTRAL`) |
| `map_x` | `INT` | `NOT NULL` | SVG X coordinate (demo layout) |
| `map_y` | `INT` | `NOT NULL` | SVG Y coordinate (demo layout) |

- Unique constraint: `UNIQUE (line_id, sequence_order)`

#### 3. `route_connections`
Directed track edges and interchange transfer edges.

| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Edge identifier |
| `line_id` | `BIGINT` | `FK -> metro_lines(id)`, `NULL` | `NULL` for cross-line `TRANSFER` |
| `from_station_id` | `BIGINT` | `FK -> stations(id)`, `NOT NULL` | Origin station |
| `to_station_id` | `BIGINT` | `FK -> stations(id)`, `NOT NULL` | Destination station |
| `connection_type` | `VARCHAR(16)` | `NOT NULL` | `TRACK` or `TRANSFER` |
| `travel_time_min` | `DECIMAL(5,2)` | `NOT NULL`, `CHECK (> 0)` | Segment duration in minutes |
| `distance_km` | `DECIMAL(6,2)` | `NOT NULL`, `DEFAULT 1.80` | Synthetic distance |
| `is_blocked` | `BOOLEAN` | `NOT NULL`, `DEFAULT FALSE` | Set during breakdown |

- Unique constraint: `UNIQUE (from_station_id, to_station_id, connection_type)`

#### 4. `trains`
| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Train identifier |
| `train_code` | `VARCHAR(16)` | `NOT NULL`, `UNIQUE` | e.g., `B-01`, `R-02`, `SP-01` |
| `line_id` | `BIGINT` | `FK -> metro_lines(id)`, `NOT NULL` | Assigned line |
| `capacity` | `INT` | `NOT NULL`, `CHECK (> 0)` | Demo default `300` |
| `is_standby` | `BOOLEAN` | `NOT NULL`, `DEFAULT FALSE` | Reserve depot train |
| `default_status` | `VARCHAR(20)` | `NOT NULL` | `ACTIVE` or `STANDBY` |
| `base_mileage_km` | `DECIMAL(10,2)` | `NOT NULL`, `DEFAULT 0` | Starting simulated mileage |
| `base_hours_since_maint` | `DECIMAL(8,2)` | `NOT NULL`, `DEFAULT 0` | Starting maintenance age |

---

### B. Simulation Execution & State Tracking

#### 5. `simulation_runs`
| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Run identifier |
| `name` | `VARCHAR(100)` | `NOT NULL` | User-friendly run name |
| `scenario` | `VARCHAR(24)` | `NOT NULL` | `NORMAL`, `PEAK_HOUR`, `BREAKDOWN` |
| `status` | `VARCHAR(20)` | `NOT NULL` | `CREATED`, `RUNNING`, `PAUSED`, `COMPLETED` |
| `current_tick` | `INT` | `NOT NULL`, `DEFAULT 0` | Current minute counter |
| `sim_start_time` | `VARCHAR(5)` | `NOT NULL`, `DEFAULT '08:00'` | Display start clock (`HH:mm`) |
| `sim_clock_time` | `VARCHAR(5)` | `NOT NULL`, `DEFAULT '08:00'` | Current clock (`HH:mm`) |
| `blue_headway_min` | `DECIMAL(5,2)` | `NOT NULL` | Active Blue Line headway |
| `red_headway_min` | `DECIMAL(5,2)` | `NOT NULL` | Active Red Line headway |
| `created_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Creation timestamp |
| `updated_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)` | Last update |

#### 6. `simulation_states`
Per-tick aggregate KPIs powering time-series analytics and before/after comparisons.

| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Snapshot ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `tick` | `INT` | `NOT NULL` | Simulated minute |
| `sim_clock_time` | `VARCHAR(5)` | `NOT NULL` | e.g., `08:15` |
| `scenario` | `VARCHAR(24)` | `NOT NULL` | Scenario active at tick |
| `avg_wait_time_min` | `DECIMAL(6,2)` | `NOT NULL` | Network avg wait |
| `max_train_load_pct` | `DECIMAL(6,2)` | `NOT NULL` | Worst train occupancy % |
| `avg_train_load_pct` | `DECIMAL(6,2)` | `NOT NULL` | Mean active train load % |
| `avg_crowding_pct` | `DECIMAL(6,2)` | `NOT NULL` | Mean platform crowding % |
| `total_waiting_passengers` | `INT` | `NOT NULL` | Sum across all stations |
| `denied_boardings_tick` | `INT` | `NOT NULL` | Left behind this tick |
| `denied_boardings_total` | `INT` | `NOT NULL` | Cumulative left behind |
| `active_disruptions` | `INT` | `NOT NULL`, `DEFAULT 0` | Active disruption count |
| `high_risk_trains` | `INT` | `NOT NULL`, `DEFAULT 0` | Count with `riskLevel=HIGH` |
| `optimization_applied` | `BOOLEAN` | `NOT NULL`, `DEFAULT FALSE` | True if tick applied optimization |
| `created_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Record timestamp |

- Unique constraint: `UNIQUE (run_id, tick)`
- Index: `IDX_sim_states_run_tick (run_id, tick)`

#### 7. `train_positions`
Per-tick spatial state and occupancy of each train.

| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Record ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `train_id` | `BIGINT` | `FK -> trains(id)`, `NOT NULL` | Train reference |
| `tick` | `INT` | `NOT NULL` | Simulated minute |
| `current_station_id` | `BIGINT` | `FK -> stations(id)`, `NOT NULL` | Current/last station |
| `next_station_id` | `BIGINT` | `FK -> stations(id)`, `NULL` | Next target station |
| `direction` | `VARCHAR(10)` | `NOT NULL` | `FORWARD`, `REVERSE` |
| `progress_pct` | `DECIMAL(5,2)` | `NOT NULL`, `DEFAULT 0` | `0.00–100.00` between stations |
| `onboard_passengers` | `INT` | `NOT NULL`, `DEFAULT 0` | Current load |
| `load_factor_pct` | `DECIMAL(6,2)` | `NOT NULL`, `DEFAULT 0` | `onboard / capacity * 100` |
| `delay_min` | `DECIMAL(5,2)` | `NOT NULL`, `DEFAULT 0` | Accumulated delay |
| `status` | `VARCHAR(20)` | `NOT NULL` | `ACTIVE`, `BOARDING`, `DELAYED`, `STANDBY`, `DISABLED`, `MAINTENANCE` |
| `dwell_remaining_ticks` | `INT` | `NOT NULL`, `DEFAULT 0` | Station stop countdown |

- Index: `IDX_train_pos_run_tick (run_id, tick)`
- Unique constraint: `UNIQUE (run_id, train_id, tick)`

---

### C. Passenger Flow Tables

#### 8. `passenger_queues`
Per-tick snapshot of waiting passengers and crowding at every station.

| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Queue snapshot ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `station_id` | `BIGINT` | `FK -> stations(id)`, `NOT NULL` | Station |
| `tick` | `INT` | `NOT NULL` | Simulated minute |
| `waiting_passengers` | `INT` | `NOT NULL`, `DEFAULT 0` | Queue length after boarding |
| `arrived_this_tick` | `INT` | `NOT NULL`, `DEFAULT 0` | Newly arrived passengers |
| `boarded_this_tick` | `INT` | `NOT NULL`, `DEFAULT 0` | Passengers who boarded |
| `alighted_this_tick` | `INT` | `NOT NULL`, `DEFAULT 0` | Passengers who exited |
| `denied_boardings` | `INT` | `NOT NULL`, `DEFAULT 0` | Left behind due to full train |
| `crowding_pct` | `DECIMAL(6,2)` | `NOT NULL`, `DEFAULT 0` | `waiting / platform_capacity * 100` |
| `avg_wait_min` | `DECIMAL(6,2)` | `NOT NULL`, `DEFAULT 0` | Estimated station wait |

- Index: `IDX_pq_run_tick (run_id, tick)`
- Unique constraint: `UNIQUE (run_id, station_id, tick)`

#### 9. `passenger_events`
Aggregate event log per arrival/boarding/transfer action (not individual people—keeps table tiny).

| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Event ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `station_id` | `BIGINT` | `FK -> stations(id)`, `NOT NULL` | Station |
| `train_id` | `BIGINT` | `FK -> trains(id)`, `NULL` | Nullable for `ARRIVAL` events |
| `tick` | `INT` | `NOT NULL` | Simulated minute |
| `event_type` | `VARCHAR(24)` | `NOT NULL` | `ARRIVAL`, `BOARDING`, `ALIGHTING`, `DENIED_BOARDING`, `TRANSFER` |
| `passenger_count` | `INT` | `NOT NULL`, `CHECK (> 0)` | Number of passengers |
| `created_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Log timestamp |

- Index: `IDX_pe_run_tick (run_id, tick)`

---

### D. Predictive Maintenance & Telemetry Tables

#### 10. `train_telemetry`
Simulated sensor snapshots sent to FastAPI ML service.

| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Telemetry ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `train_id` | `BIGINT` | `FK -> trains(id)`, `NOT NULL` | Train |
| `tick` | `INT` | `NOT NULL` | Simulated minute |
| `motor_temp_c` | `DECIMAL(6,2)` | `NOT NULL` | Motor temperature (°C) |
| `brake_pressure_bar` | `DECIMAL(5,2)` | `NOT NULL` | Brake pressure (bar) |
| `vibration_mm_s` | `DECIMAL(5,2)` | `NOT NULL` | Vibration RMS (mm/s) |
| `door_fault_count` | `INT` | `NOT NULL`, `DEFAULT 0` | Recent door fault count |
| `mileage_km` | `DECIMAL(10,2)` | `NOT NULL` | Cumulative simulated km |
| `hours_since_maintenance` | `DECIMAL(8,2)` | `NOT NULL` | Hours since last maintenance |
| `recorded_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Timestamp |

- Index: `IDX_telemetry_run_train_tick (run_id, train_id, tick)`

#### 11. `failure_predictions`
ML or fallback rule outputs linked back to the exact telemetry row used.

| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Prediction ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `train_id` | `BIGINT` | `FK -> trains(id)`, `NOT NULL` | Assessed train |
| `telemetry_id` | `BIGINT` | `FK -> train_telemetry(id)`, `NOT NULL` | Source reading |
| `tick` | `INT` | `NOT NULL` | Simulated minute |
| `failure_probability` | `DECIMAL(5,4)` | `NOT NULL` | `0.0000–1.0000` |
| `risk_level` | `VARCHAR(10)` | `NOT NULL` | `LOW`, `MEDIUM`, `HIGH` |
| `model_source` | `VARCHAR(20)` | `NOT NULL` | `FASTAPI_ML` or `JAVA_FALLBACK` |
| `model_version` | `VARCHAR(32)` | `NOT NULL` | e.g., `rf-v1-synthetic` or `rule-v1` |
| `top_factors_json` | `JSON` | `NULL` | Array of human-readable factor strings |
| `predicted_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Timestamp |

- Index: `IDX_pred_run_tick (run_id, tick)`

---

### E. Disruptions, Alerts & Optimization Tables

#### 12. `disruptions`
| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Disruption ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `disruption_type` | `VARCHAR(24)` | `NOT NULL` | `TRAIN_BREAKDOWN`, `PASSENGER_SURGE`, `SPEED_RESTRICTION` |
| `severity` | `VARCHAR(10)` | `NOT NULL` | `LOW`, `MEDIUM`, `HIGH` |
| `train_id` | `BIGINT` | `FK -> trains(id)`, `NULL` | Target train (if applicable) |
| `station_id` | `BIGINT` | `FK -> stations(id)`, `NULL` | Target station (if applicable) |
| `tick_started` | `INT` | `NOT NULL` | Start minute |
| `tick_resolved` | `INT` | `NULL` | Resolution minute |
| `is_active` | `BOOLEAN` | `NOT NULL`, `DEFAULT TRUE` | Active flag |
| `description` | `VARCHAR(255)` | `NOT NULL` | Summary shown in UI |
| `created_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Timestamp |

- Index: `IDX_disruptions_run_active (run_id, is_active)`

#### 13. `alerts`
| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Alert ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `tick` | `INT` | `NOT NULL` | Minute raised |
| `alert_type` | `VARCHAR(28)` | `NOT NULL` | `PREDICTIVE_FAILURE`, `OVERCROWDING`, `BREAKDOWN`, `OPTIMIZATION_APPLIED` |
| `severity` | `VARCHAR(10)` | `NOT NULL` | `INFO`, `WARNING`, `CRITICAL` |
| `entity_type` | `VARCHAR(16)` | `NOT NULL` | `TRAIN`, `STATION`, `LINE`, `SYSTEM` |
| `entity_ref` | `VARCHAR(40)` | `NOT NULL` | e.g., `B-02`, `BL-03`, `BLUE` |
| `message` | `VARCHAR(255)` | `NOT NULL` | Operator message |
| `acknowledged` | `BOOLEAN` | `NOT NULL`, `DEFAULT FALSE` | Ack flag |
| `created_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Timestamp |

- Index: `IDX_alerts_run_ack (run_id, acknowledged, tick)`

#### 14. `optimization_results`
| Column | Data Type | Key / Constraints | Notes |
|---|---|---|---|
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT` | Optimization plan ID |
| `run_id` | `BIGINT` | `FK -> simulation_runs(id)`, `NOT NULL` | Simulation run |
| `line_id` | `BIGINT` | `FK -> metro_lines(id)`, `NOT NULL` | Target line |
| `tick` | `INT` | `NOT NULL` | Minute calculated |
| `status` | `VARCHAR(16)` | `NOT NULL` | `PREVIEW`, `APPLIED`, `DISMISSED` |
| `trigger_reason` | `VARCHAR(64)` | `NOT NULL` | e.g., `PEAK_CROWDING`, `TRAIN_BREAKDOWN` |
| `current_headway_min` | `DECIMAL(5,2)` | `NOT NULL` | Before headway |
| `recommended_headway_min` | `DECIMAL(5,2)` | `NOT NULL` | After headway |
| `standby_trains_to_deploy` | `INT` | `NOT NULL`, `DEFAULT 0` | Standby count (`k`) |
| `cost_score_before` | `DECIMAL(10,3)` | `NOT NULL` | Objective `J` baseline |
| `cost_score_after` | `DECIMAL(10,3)` | `NOT NULL` | Objective `J` optimized |
| `before_avg_wait_min` | `DECIMAL(6,2)` | `NOT NULL` | Baseline wait time |
| `after_avg_wait_min` | `DECIMAL(6,2)` | `NOT NULL` | Projected wait time |
| `before_max_load_pct` | `DECIMAL(6,2)` | `NOT NULL` | Baseline max train load % |
| `after_max_load_pct` | `DECIMAL(6,2)` | `NOT NULL` | Projected max train load % |
| `before_denied_boardings` | `INT` | `NOT NULL` | Baseline left behind |
| `after_denied_boardings` | `INT` | `NOT NULL` | Projected left behind |
| `action_summary` | `VARCHAR(255)` | `NOT NULL` | Plain-English operator action |
| `rationale_json` | `JSON` | `NULL` | Formula inputs & details |
| `applied_at` | `DATETIME(3)` | `NULL` | Filled when applied |
| `created_at` | `DATETIME(3)` | `NOT NULL`, `DEFAULT CURRENT_TIMESTAMP(3)` | Timestamp |

- Index: `IDX_opt_run_status (run_id, status)`

---

## 3. Why This Schema Fits a 24-Hour Hackathon

- **Zero over-normalization:** No separate junction tables for minor metadata; JSON columns are used only for explanatory payloads (`top_factors_json`, `rationale_json`).
- **Fast polling queries:** Every time-series table carries a composite index on `(run_id, tick)`.
- **Full audit trail:** You can demonstrate exact cause-and-effect (`train_telemetry` → `failure_predictions` → `alerts` → `optimization_results`).
- **Replayable runs:** Starting a new simulation run never overwrites previous scenario runs, enabling side-by-side comparisons.
