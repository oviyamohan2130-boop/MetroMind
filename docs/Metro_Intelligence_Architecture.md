# MetroMind Intelligence — System Architecture

> **Disclaimer:** All metro network data, passenger flows, failure telemetry, and ML datasets in MetroMind Intelligence are **synthetic demo data** designed for prototyping and academic/hackathon presentation. They are not connected to live transit systems and are not validated for real-world safety decisions.

---

## 1. High-Level Architecture

```mermaid
flowchart LR
    subgraph UI["Frontend (React 19 + Vite, :5173)"]
        Home["Control Home"]
        Overview["Overview & Live Network"]
        SimUI["Simulation Controls"]
        MaintUI["Predictive Maintenance"]
        OptUI["Optimization"]
        AnalyticsUI["Analytics & Demand AI"]
    end

    subgraph API["Backend (Java 21 + Spring Boot 3.4.3, :8080)"]
        NetCtrl["NetworkController"]
        SimCtrl["SimulationController"]
        DisruptCtrl["DisruptionController / AlertController"]
        MaintCtrl["MaintenanceController"]
        OptCtrl["OptimizationController"]
        AnalyticsCtrl["AnalyticsController / DemandForecastController"]
        Services["Domain Services\n(Simulation, PassengerFlow, Telemetry,\nDisruption, Optimization, FailureClient, DemandClient)"]
    end

    subgraph DB["Persistence (MySQL 8, :3306)"]
        MySQL[("metro_intelligence\n14 Relational Tables")]
    end

    subgraph ML["AI/ML Service (Python 3.11 + FastAPI, :8000)"]
        Health["GET /health"]
        FailML["POST /predict/failure-batch\nRandomForestClassifier\n(rf-v1-synthetic)"]
        DemandML["POST /predict/demand-forecast\nRandomForestRegressor\n(demand-rf-v1-synthetic)"]
    end

    UI -->|"Axios REST / JSON (CORS :5173)"| API
    API --> Services
    Services -->|"Spring Data JPA / Hibernate"| MySQL
    Services -->|"RestClient (2s timeout) + JAVA_FALLBACK"| ML
```

---

## 2. Technology Stack

| Layer | Technologies | Port |
| --- | --- | --- |
| **Frontend** | React 19, Vite 6, Tailwind CSS v4, Axios, Recharts, Lucide React, Custom SVG Map & Local Architectural SVGs | `5173` |
| **Backend** | Java 21, Spring Boot 3.4.3, Spring Web, Spring Data JPA, Hibernate ORM, Bean Validation, `RestClient` | `8080` |
| **Database** | MySQL 8 (`metro_intelligence`); H2 `MODE=MySQL` for automated Maven integration tests | `3306` |
| **AI / ML** | Python 3.11, FastAPI, Uvicorn, Scikit-learn, Pandas, NumPy, Joblib | `8000` |

---

## 3. Core Network Topology (Idempotently Seeded)

Seeded on startup by `NetworkSeedService` / `NetworkSeedRunner` only when tables are empty:

- **Lines (`metro_lines`):**
  - `BLUE` (Blue Line, `#2563EB`, base headway `6.0 min`, bounds `2.0–10.0 min`, cycle `36.0 min`)
  - `RED` (Red Line, `#DC2626`, base headway `6.0 min`, bounds `2.0–10.0 min`, cycle `34.0 min`)
- **Stations (`stations`):** 12 total (`BL-01..BL-06` and `RD-01..RD-06`), with `BL-03` & `RD-03` linked at interchange hub `HUB_CENTRAL` (`platformCapacity = 400`; regular stations `250`).
- **Route Connections (`route_connections`):** 10 `TRACK` edges + 1 `TRANSFER` edge (`BL-03 ↔ RD-03`).
- **Fleet (`trains`):** 12 trains (300 passenger capacity each) — 10 active (`B-01..B-05`, `R-01..R-05`) and 2 standby (`SP-01`, `SP-02`).

---

## 4. Relational Database Schema (14 Entities)

| # | Table | Purpose |
| --- | --- | --- |
| 1 | `metro_lines` | Line definitions, colors, headway bounds, round-trip cycle time |
| 2 | `stations` | Station codes, coordinates, platform capacities, base arrival rates, interchange groups |
| 3 | `route_connections` | Directed track/transfer edges, travel times, distances, blocked flags |
| 4 | `trains` | Fleet roster, line assignment, capacity, standby flag, default status |
| 5 | `simulation_runs` | Named runs, scenario (`NORMAL`/`PEAK_HOUR`/`BREAKDOWN`), status, clock time, headways |
| 6 | `simulation_states` | Per-tick KPI snapshots (waiting passengers, avg/max load, avg wait, denied boardings) |
| 7 | `train_positions` | Per-tick location, segment, progress %, onboard count, delay |
| 8 | `passenger_queues` | Per-tick station queue counts, crowding %, waiting times |
| 9 | `passenger_events` | Detailed arrivals, boardings, alightings, and denied boardings |
| 10 | `train_telemetry` | Six-feature synthetic sensor snapshots per train/tick |
| 11 | `failure_predictions` | Persisted failure probabilities, risk levels, model source & version |
| 12 | `disruptions` | Injected or scenario-triggered disruptions with resolve timestamps |
| 13 | `alerts` | Operational, crowding, breakdown, predictive-failure & optimization alerts |
| 14 | `optimization_results` | Preview/applied optimization plans, headways, scores & `rationale_json` before/after snapshots |

---

## 5. REST API Surface (Spring Boot `:8080/api`)

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/network` | Returns lines, stations, route connections, and fleet roster |
| `POST` | `/api/simulation/runs` | Creates a new simulation run and initializes tick `0` |
| `POST` | `/api/simulation/{runId}/tick` (and `/runs/{runId}/tick`) | Advances simulation by `steps` ticks |
| `POST` | `/api/simulation/{runId}/advance` | Alias for advancing multiple ticks |
| `GET` | `/api/simulation/{runId}/state` (and `/runs/{runId}/state`) | Full state: KPIs, queues, trains, active disruptions, recent alerts |
| `POST` | `/api/simulation/{runId}/pause` | Pauses a simulation run |
| `POST` | `/api/simulation/{runId}/resume` | Resumes a paused simulation run |
| `POST` | `/api/simulation/{runId}/scenario` | Switches between `NORMAL`, `PEAK_HOUR`, and `BREAKDOWN` |
| `POST` | `/api/disruptions` | Injects a disruption and records an alert |
| `POST` | `/api/disruptions/{id}/resolve` | Marks disruption resolved and persists timestamp |
| `GET` | `/api/alerts` | Retrieves filtered alerts (`runId`, severity, type, status) |
| `GET` | `/api/analytics/timeseries` | Chronological persisted KPI points across ticks |
| `POST` / `GET` | `/api/analytics/demand-forecast` | 15 / 30 / 60-min station demand forecast (`PYTHON_ML` / `JAVA_FALLBACK`) |
| `POST` | `/api/maintenance/failure-batch` | Batch failure risk evaluation (`FASTAPI_ML` / `JAVA_FALLBACK`) |
| `POST` | `/api/optimization/preview` | Deterministic headway/standby optimization with 30-min lookahead |
| `POST` | `/api/optimization/apply` | Applies a preview (SHA-256 `stateVersion` checked to reject stale previews) |
| `GET` | `/api/optimization/{optimizationId}/comparison` | Actual measured before/after KPI deltas & safe percentage improvements |

---

## 6. AI / ML Pipeline (`ai-service/`, `:8000`)

### A. Predictive Failure Detection (`rf-v1-synthetic`)
- **Model:** `RandomForestClassifier` trained via `scripts/train_model.py` (`6,000` synthetic rows: `4,800` train / `1,200` test, `RANDOM_STATE=42`).
- **Artifact:** `models/failure_rf_model.joblib`
- **Features (6):** `motorTempC`, `brakePressureBar`, `vibrationMmS`, `doorFaultCount`, `mileageKm`, `hoursSinceMaintenance`.
- **Prediction Horizon:** Next **60 simulated minutes**.
- **Risk Thresholds:** `LOW` (`< 0.40`), `MEDIUM` (`0.40–0.69`), `HIGH` (`>= 0.70`).
- **Held-Out Evaluation (`models/evaluation_metrics.json`):** Accuracy `0.9825`, Precision `0.9609`, Recall `0.9485`, F1 `0.9546`, Confusion Matrix `[[958, 9], [12, 221]]`.
- **Feature Importances:** `vibrationMmS` (`0.2839`), `brakePressureBar` (`0.2332`), `hoursSinceMaintenance` (`0.2084`), `motorTempC` (`0.1873`), `mileageKm` (`0.0757`), `doorFaultCount` (`0.0114`).

### B. Passenger Demand Forecasting (`demand-rf-v1-synthetic`)
- **Model:** `RandomForestRegressor` trained via `scripts/train_demand_model.py` (`7,200` synthetic rows: `5,760` train / `1,440` test).
- **Artifact:** `models/demand_rf_model.joblib`
- **Forecast Intervals:** `15`, `30`, and `60` simulated minutes.
- **Held-Out Evaluation (`models/demand_evaluation_metrics.json`):** Overall `MAE = 42.777`, `RMSE = 72.329`, `R² = 0.9868` (`15m`: MAE `18.041`, `30m`: MAE `41.224`, `60m`: MAE `68.588`).

### C. Timeout & Deterministic Fallback
Spring Boot uses a shared `RestClient` (`2000 ms` timeout) pointing to `http://localhost:8000`. If FastAPI is unreachable, times out, or returns HTTP `503`:
- Failure predictions fall back cleanly to `JAVA_FALLBACK` heuristic estimates.
- Demand forecasts fall back cleanly to `JAVA_FALLBACK` deterministic formulas.
- Responses explicitly expose `modelSource` so UI badges never misrepresent fallback output as ML inference.

---

## 7. Deterministic Optimization Engine

1. **Feasible Headway Bounds:**
   - Fleet-constrained minimum: `h_fleet = T_cycle / N_active`
   - Demand-capacity headway: `h_cap = (C * rho_target) / lambda_max`
   - Candidate grid: `0.5 min` increments within `[minHeadwayMin, maxHeadwayMin]` across `k = 0 .. S_available` standby deployments.
2. **Exact Conservation 30-Minute Lookahead:** Evaluates every feasible `(k, h)` candidate against identical initial queues and deterministic arrival rates, computing `unservedDenied = totalDemand - totalBoarded` and Little's Law queue wait time.
3. **Objective Function:**
   ```text
   J(k, h) = w1 * avg_wait + w2 * overcrowding_penalty + w3 * (denied_boardings / 10) + w4 * k
   ```
4. **Explicit Feasibility & Stale-Preview Guard:** Reports `baselineFeasible`, `capacityShortage`, and `additionalTrainsNeeded` explicitly (returning HTTP `409` if no feasible candidate exists or if simulation state changed since preview via SHA-256 `stateVersion`).
5. **Projection vs. Actual Measurement:** Preview KPIs are labeled strictly as **PROJECTED (30-min model lookahead)**. Post-apply measurements are persisted separately in `optimization_results.rationale_json` and served via `GET /api/optimization/{id}/comparison` with zero-safe percentage calculations.

---

## 8. Frontend Architecture & Mode Isolation

- **Pages:** `LandingPage` (`Control Home`), `OverviewPage`, `MetroMapPage`, `SimulationPage`, `MaintenancePage`, `OptimizationPage`, `AnalyticsPage`.
- **Central State & API:** `useMetroControl.js` + `metroApi.js` + `apiClient.js` (reads `VITE_API_BASE_URL`, defaults to `http://localhost:8080/api`).
- **Strict Mode Isolation:** `Live API` mode displays strictly real Spring Boot / MySQL / FastAPI responses. `Sample Preview` mode (`previewSampleData.js`) is isolated behind an explicit top-bar toggle and never mixes synthetic sample data with live API results.
- **Local Visual Assets:** Bespoke architectural SVG scenes stored under `frontend/public/images/` (no external hotlinked URLs).
