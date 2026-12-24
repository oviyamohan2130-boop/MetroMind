# System Architecture — Smart Metro Simulation & Predictive Optimization Platform

> **Scope:** Hour 0–2 Setup & Contract Blueprint (24-Hour National Hackathon).
> **Data Disclaimer:** All stations, trains, passenger demand curves, telemetry readings, and failure labels are **synthetic demo assumptions**, NOT real Chennai Metro operational data or live railway connections.

---

## 1. Project Objective

Build a working, locally hosted intelligent metro control platform (`metro-intelligence`) that can:

1. Simulate discrete-tick train movement across two intersecting metro lines (**Blue Line** and **Red Line**).
2. Track passenger arrival demand, station queues, boarding, denied boardings, and platform crowding.
3. Support `NORMAL`, `PEAK_HOUR`, and `BREAKDOWN` simulation scenarios.
4. Predict potential train failures using a Scikit-learn `RandomForestClassifier` served via FastAPI (with a deterministic Java fallback).
5. Optimize train headways and standby train dispatch using explicit transit-engineering math and cost scoring.
6. Compare operational KPIs **before vs. after optimization**.

---

## 2. Fixed Technology Stack

| Layer | Technologies | Notes |
|---|---|---|
| **Frontend** | React 19, Vite, Tailwind CSS, Axios, Recharts, Lucide React, Custom SVG Map | Runs locally on port `5173`. Polls Spring Boot REST API every 2–3 seconds during auto-play. |
| **Backend** | Java 21, Spring Boot, Spring Web, Spring Data JPA, Spring Validation, `RestClient` | Runs locally on port `8080`. Central orchestrator for simulation, persistence, optimization, and ML calls. |
| **Database** | MySQL 8, Hibernate ORM, JPA | Runs locally on port `3306`, schema `metro_intelligence`. |
| **AI/ML** | Python 3.11+, FastAPI, Scikit-learn, Pandas, NumPy, Joblib, `RandomForestClassifier` | Runs locally on port `8000`. Serves batch failure risk predictions. |

---

## 3. Architecture Diagram (Mermaid)

```mermaid
flowchart TB
    subgraph FE["Frontend — React 19 + Vite (Port 5173)"]
        RCC["React Control Center"]
        SVG["Metro SVG Map"]
        SD["Simulation Dashboard"]
        PMD["Predictive Maintenance Dashboard"]
        OD["Optimization Dashboard"]
    end

    subgraph BE["Backend — Java 21 + Spring Boot (Port 8080)"]
        API["Spring Boot REST API<br/>(Controllers + Validation)"]
        SIM["SimulationService"]
        PF["PassengerFlowService"]
        DIS["DisruptionService"]
        OPT["OptimizationService"]
        FC["FailureClientService<br/>(RestClient + Java Fallback)"]
    end

    subgraph DB["Persistence — MySQL 8 (Port 3306)"]
        MYSQL[("MySQL Database<br/>14 Relational Tables")]
    end

    subgraph ML["AI/ML Service — Python + FastAPI (Port 8000)"]
        FAST["Python FastAPI ML Service<br/>(POST /predict/failure-batch)"]
        RF["Random Forest Failure<br/>Prediction Model (.joblib)"]
    end

    %% Frontend internal composition
    RCC --> SVG
    RCC --> SD
    RCC --> PMD
    RCC --> OD

    %% Frontend <-> Backend REST API
    SD <-->|"HTTP REST / JSON<br/>Runs, Ticks, State, Scenarios"| API
    SVG <-->|"HTTP REST / JSON<br/>Network & Positions"| API
    PMD <-->|"HTTP REST / JSON<br/>Telemetry, Predictions, Alerts"| API
    OD <-->|"HTTP REST / JSON<br/>Preview, Apply, Analytics"| API

    %% Controller -> Service delegation
    API --> SIM
    API --> DIS
    API --> OPT
    API --> FC

    %% Service interactions
    SIM --> PF
    SIM --> DIS
    SIM --> FC
    OPT --> PF

    %% Backend <-> MySQL (JPA / Hibernate)
    SIM <-->|"JDBC / JPA"| MYSQL
    PF <-->|"JDBC / JPA"| MYSQL
    DIS <-->|"JDBC / JPA"| MYSQL
    OPT <-->|"JDBC / JPA"| MYSQL
    FC <-->|"JDBC / JPA"| MYSQL

    %% Backend <-> FastAPI ML Service
    FC -->|"HTTP POST /predict/failure-batch<br/>(JSON, 2s timeout)"| FAST
    FAST -->|"Predict probabilities"| RF
    RF -->|"failureProbability + riskLevel"| FAST
    FAST -->|"JSON Response"| FC
```

---

## 4. Component Responsibilities

### Frontend (React 19 + Vite)
| Component | Responsibility |
|---|---|
| **React Control Center** | Top-level application shell, routing/tabs, scenario playback controls (`Play`, `Pause`, `Step +1`, `Fast-Forward`), active `runId` context, and Axios API polling loop. |
| **Metro SVG Map** | Custom lightweight SVG schematic of the Blue and Red lines showing stations colored by crowding %, `Central Interchange` hub, live train positions, load badges, and fault/high-risk pulsing indicators. |
| **Simulation Dashboard** | KPI summary cards (average wait time, max train load, crowded stations, denied boardings, high-risk trains), alerts feed, and time-series passenger/wait charts (Recharts). |
| **Predictive Maintenance Dashboard** | Displays train telemetry table (`motorTempC`, `brakePressureBar`, `vibrationMmS`, `doorFaultCount`, `mileageKm`, `hoursSinceMaintenance`), failure probability, risk badges, top risk factors, and active `modelSource` (`FASTAPI_ML` vs `JAVA_FALLBACK`). |
| **Optimization Dashboard** | Shows optimization preview recommendations, standby train dispatch count, recommended headways, before/after KPI bar charts (Recharts), formula breakdown, and the `Apply` action button. |

### Backend (Java 21 + Spring Boot)
| Component | Responsibility |
|---|---|
| **Spring Boot REST API** | Exposes the 12 contract REST endpoints under `/api/**`, validates request DTOs using Spring Validation, configures CORS for `http://localhost:5173`, and handles global errors consistently. |
| **SimulationService** | Owns simulation lifecycle (`CREATED`, `RUNNING`, `PAUSED`, `COMPLETED`), advances discrete ticks (`1 tick = 1 simulated minute`), updates train positions along `route_connections`, updates `simulation_states`, and triggers telemetry generation. |
| **PassengerFlowService** | Computes station passenger arrivals per tick using scenario multipliers (`NORMAL`, `PEAK_HOUR`, `BREAKDOWN`), updates `passenger_queues`, executes alighting/boarding respecting train `capacity`, logs `passenger_events`, calculates `deniedBoardings`, and computes station wait times. |
| **DisruptionService** | Injects disruptions (`TRAIN_BREAKDOWN`, `PASSENGER_SURGE`, `SPEED_RESTRICTION`), marks affected trains/segments, generates `alerts`, and resolves disruptions cleanly. |
| **OptimizationService** | Performs deterministic transit math (capacity headway, fleet headway, expected wait time, candidate cost function `J`), generates `PREVIEW` plans with projected before/after KPIs, and executes `APPLY` actions (updating target headways and deploying standby trains). |
| **FailureClientService** | Calls Python FastAPI `POST /predict/failure-batch` using Spring `RestClient` (2-second timeout). Persists `failure_predictions` and creates `PREDICTIVE_FAILURE` alerts. Falls back automatically to deterministic Java rules (`JAVA_FALLBACK`) if FastAPI is unreachable. |

### Persistence & AI/ML
| Component | Responsibility |
|---|---|
| **MySQL Database** | Single source of truth for static network topology, simulation runs, per-tick snapshots, queues, telemetry, failure predictions, disruptions, alerts, and optimization results. |
| **Python FastAPI ML Service** | Lightweight stateless inference server exposing `GET /health` and `POST /predict/failure-batch`. Validates incoming sensor batches using Pydantic and returns predictions in `camelCase` JSON matching Java DTOs. |
| **Random Forest Failure Prediction Model** | Scikit-learn `RandomForestClassifier` serialized with `joblib`. Trained later (Hour 2–6) on synthetic sensor telemetry to output `failureProbability` (`0.0–1.0`) and `riskLevel` (`LOW`/`MEDIUM`/`HIGH`). |

---

## 5. Key Architectural Rules & Why They Exist

1. **Single gateway pattern:** React only communicates with Spring Boot; Spring Boot is the only service talking to MySQL and FastAPI. *Why:* Simplifies CORS, centralizes validation, and keeps business rules in one language.
2. **REST polling instead of WebSockets:** React polls `GET /api/simulation/runs/{runId}/state` every 2–3 seconds during auto-play. *Why:* Eliminates connection-drop debugging on hackathon Wi-Fi while delivering smooth updates.
3. **Graceful ML degradation:** `FailureClientService` enforces a 2-second timeout and automatically switches to `JAVA_FALLBACK` rules. *Why:* Ensures the hackathon demo never breaks if the Python process is offline.
4. **Discrete-tick determinism:** Time advances strictly in integer minutes (`tick`). *Why:* Makes bugs reproducible, enables instant fast-forwarding through peak hours, and allows exact before/after comparisons.
5. **Strict `camelCase` JSON across all three runtimes:** Java DTOs, FastAPI Pydantic schemas, and React components use identical property names. *Why:* Prevents subtle serialization bugs during late-night integration.

---

## 6. Local Port & Startup Topology

| Service | Host / URL | Purpose |
|---|---|---|
| React + Vite | `http://localhost:5173` | Control Center UI |
| Spring Boot API | `http://localhost:8080/api` | REST API & Orchestrator |
| MySQL 8 | `localhost:3306/metro_intelligence` | Relational Database |
| FastAPI ML Service | `http://localhost:8000` | ML Inference API |

---

## 7. Security & Hackathon Scope Guardrails

- Runs purely on localhost with simulated data; **no connection to real railway SCADA, signaling, or live APIs**.
- User authentication/JWT is intentionally omitted for the 24-hour MVP to prioritize simulation, ML prediction, and optimization accuracy.
- Database credentials and service URLs are externalized via `.env` / environment variables (never hardcoded secrets).
