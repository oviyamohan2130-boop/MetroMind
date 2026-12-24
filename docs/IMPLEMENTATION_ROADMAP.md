# 24-Hour Implementation Roadmap & Simulation Assumptions

> **Goal:** Working end-to-end MVP by **Hour 10**. Feature freeze at **Hour 22**.
> **Current Phase:** Hour 0–2 (Setup & Contract).

---

## 1. Initial Simulation Rules & Demo Assumptions

> **Important:** Every value below is a **synthetic demo assumption**, NOT real Chennai Metro operational data.

| Parameter | Demo Value | Purpose |
|---|---|---|
| Metro lines | 2 (`BLUE` Blue Line, `RED` Red Line) | Clear visualization + interchange transfers |
| Stations per line | 6 (`BL-01`–`BL-06`, `RD-01`–`RD-06`) | Fits cleanly on one SVG map |
| Interchange hub | `Central Interchange` (`BL-03` ↔ `RD-03`, `HUB_CENTRAL`) | Shows cross-line crowding |
| Active trains | 10 (5 Blue: `B-01`–`B-05`, 5 Red: `R-01`–`R-05`) | Visible continuous headway spacing |
| Standby trains | 2 (`SP-01` Blue, `SP-02` Red) | Available for optimization dispatch |
| Train capacity | `300` passengers/train | Enforced hard limit on boarding |
| Platform capacity | `250` regular, `400` interchange | Crowding % denominator |
| Tick duration | `1 tick = 1 simulated minute` | Fast-forward & reproducibility |
| Station dwell time | `1` tick | Brief boarding window |
| Segment travel time | `2–4` minutes (`TRACK`), `2` min (`TRANSFER`) | Realistic line cycle times (~36 / ~34 min) |
| Headway bounds | Base `6.0`, min `2.0`, max `10.0` min | Safety & service limits |
| `NORMAL` demand | `1.0x` base arrival rate (8–22 pax/min) | Healthy load (~40–60%) |
| `PEAK_HOUR` demand | `2.2x` overall, `2.6x` hub/Tech Park | Drives load >90% & denied boardings |
| `BREAKDOWN` scenario | 1 disabled train + `1.5x` demand near hub | Demonstrates disruption cascade & recovery |
| Crowding alert | `>= 80%` platform crowding OR `>= 90%` train load | Emits `OVERCROWDING` alert |
| Predictive alert | `failureProbability >= 0.70` | Emits `PREDICTIVE_FAILURE` (`CRITICAL`) |

### Demo Station Table (Synthetic)
- **Blue Line (`#2563EB`):** `BL-01` Northgate → `BL-02` Tech Park → `BL-03` Central Interchange → `BL-04` City Hall → `BL-05` Riverfront → `BL-06` Airport Terminal
- **Red Line (`#DC2626`):** `RD-01` Westgate → `RD-02` University → `RD-03` Central Interchange → `RD-04` Market Square → `RD-05` Stadium → `RD-06` Harbor End

---

## 2. Hour 0–2 Setup & Contract Checklist

### 0–30 Minutes
- [x] Finalize architecture (`SYSTEM_ARCHITECTURE.md`)
- [x] Confirm fixed technology stack (React 19 + Vite, Java 21 + Spring Boot, MySQL 8, Python 3.11+ + FastAPI + Scikit-learn)
- [x] Agree on naming conventions (`snake_case` SQL, `camelCase` JSON, `UPPER_SNAKE_CASE` enums)

### 30–60 Minutes
- [x] Create `metro-intelligence/` repository structure (`frontend/`, `backend/`, `ai-service/`, `docs/`)
- [x] Define 14-table MySQL relational schema + ER diagram (`DATABASE_SCHEMA.md` + `schema-reference.sql`)
- [x] Initialize Spring Boot, React + Vite, and FastAPI skeleton files & config templates

### 60–90 Minutes
- [x] Define shared JSON payloads (`JSON_DATA_CONTRACTS.md`)
- [x] Finalize 12 REST API contracts (`API_CONTRACTS.md`)
- [x] Define Java–Python ML integration + fallback contract (`ML_INTEGRATION.md`)
- [x] Define mathematical optimization contract (`OPTIMIZATION_DESIGN.md`)

### 90–120 Minutes (Verification Gate Before Hour 2)
- [x] Verify skeleton files and config consistency across all three apps
- [ ] Configure `JAVA_HOME` to `C:\Program Files\Java\jdk-21` in terminal/IDE *(JDK 21 is installed; default PATH currently points to JDK 17)*
- [ ] Install & verify local MySQL 8 server and create `metro_intelligence` database *(not yet detected on PATH)*
- [ ] Run `npm install` in `frontend/`, `mvn dependency:resolve` in `backend/`, and install `requirements.txt` in `ai-service/` venv
- [ ] Team review of integration contracts and assign Hour 2–6 tasks

---

## 3. Hour 2–24 Execution Plan

| Window | Milestone | Concrete Deliverables |
|---|---|---|
| **Hour 2–6** | **Core Simulation + ML Training** | Seed Blue/Red network in MySQL; build `SimulationService` & `PassengerFlowService` (`NORMAL`, `PEAK_HOUR`); generate synthetic dataset & train `RandomForestClassifier` (`models/failure_rf_model.joblib`); start static SVG map + shell layout in React. |
| **Hour 6–10** | **Working End-to-End MVP** | Connect React Control Center to `/api/network`, `/runs`, `/tick`, `/state`, `/scenario`. Verify trains move, queues fill, crowding colors change, and charts plot ticks. |
| **Hour 10–14** | **Disruptions + Live ML Integration** | Implement `DisruptionService` (`POST /api/disruptions`, `/resolve`), telemetry drift, `FailureClientService` (FastAPI + Java fallback), `GET /api/alerts`, and Predictive Maintenance Dashboard. |
| **Hour 14–18** | **Optimization Engine** | Implement `OptimizationService` (`preview` + `apply` with exact headway math, standby dispatch, and cost function `J`). Build Optimization Dashboard + Before/After bar chart + formula drawer. |
| **Hour 18–20** | **Analytics & Polish** | Complete `GET /api/analytics/timeseries`, vertical optimization marker on wait-time chart, error handling, loading states, dark-mode projector polish. |
| **Hour 20–22** | **Testing & Demo Rehearsal** | Test `NORMAL`, `PEAK_HOUR → Preview → Apply`, `HIGH-risk telemetry → Alert → Breakdown → Recovery`, and FastAPI-down `JAVA_FALLBACK`. |
| **Hour 22–24** | **Feature Freeze & Pitch** | Freeze code, verify clean startup commands, record backup demo video, finalize 3-minute pitch highlighting real math & fallback resilience. |

---

## 4. Hour 2–6 Immediate Next Tasks

1. **Backend:** Create JPA entities for all 14 tables, Spring Data repositories, and startup `NetworkSeedService` (Blue + Red lines, 12 stations, route connections, 12 trains).
2. **Backend:** Implement `SimulationService` + `PassengerFlowService` for discrete ticks and `NORMAL`/`PEAK_HOUR` scenarios.
3. **AI/ML:** Write `ai-service/scripts/train_model.py` (fixed seed synthetic telemetry generator + `RandomForestClassifier` training + precision/recall report) and save `models/failure_rf_model.joblib`.
4. **Frontend:** Install npm packages, configure Tailwind CSS, create `TopControlBar` and static `MetroNetworkMap` SVG using the coordinates in `stations`.
