# MetroMind Intelligence — User Guide

> **Disclaimer:** MetroMind Intelligence is a simulated demonstration platform using synthetic metro topology, passenger demand, and sensor telemetry. It is **not** connected to live Chennai Metro or any real railway infrastructure, and its ML predictions are **not** validated for real-world safety decisions.

---

## 1. Prerequisites & System Requirements

| Component | Required Version | Purpose |
| --- | --- | --- |
| **Java JDK** | Java 21 (`C:\Program Files\Java\jdk-21`) | Spring Boot 3.4.3 backend API |
| **Apache Maven** | 3.9+ | Building and testing the Java backend |
| **MySQL Server** | MySQL 8.x | Relational persistence (`metro_intelligence`) |
| **Python** | 3.11+ (`ai-service/venv`) | FastAPI + Scikit-learn ML service |
| **Node.js & npm** | Node 18+ / npm 9+ | React 19 + Vite 6 frontend |

---

## 2. Project Folder Overview

```text
metro-intelligence/
├── frontend/      # React 19 + Vite + Tailwind CSS + Recharts + Axios (port 5173)
│   ├── public/images/  # Local architectural metro SVG visuals
│   └── src/       # Pages, reusable components, hooks, API client
├── backend/       # Java 21 + Spring Boot 3.4.3 + JPA + MySQL (port 8080)
├── ai-service/    # Python 3.11 + FastAPI + Scikit-learn Random Forest (port 8000)
│   ├── models/    # Trained .joblib artifacts & evaluation metrics JSON
│   ├── scripts/   # Synthetic data generation & training scripts
│   └── tests/     # Unit & endpoint regression tests
└── docs/          # Blueprint specs, user guides, PDF, and screenshots
```

---

## 3. Opening the Project

Open Windows PowerShell or VS Code inside the project directory:

```powershell
cd C:\Users\Oviya\OneDrive\Desktop\metro\metro-intelligence
```

---

## 4. Starting All Four Services (Step-by-Step)

Start the services in the order below using **separate PowerShell terminals**.

### Step 1: Start MySQL 8 (Port `3306`)

Ensure the Windows MySQL 8 service is running (either via **Services.msc** → `MySQL80` → **Start**, or an elevated PowerShell):

```powershell
Get-Service MySQL*
# If Stopped, run in Administrator PowerShell:
Start-Service MySQL80
```

Verify the database `metro_intelligence` exists:

```sql
CREATE DATABASE IF NOT EXISTS metro_intelligence;
```

Set your database credentials via environment variables (do **not** commit real passwords to git):

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/metro_intelligence"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="<your-mysql-password>"
```

### Step 2: Start Python FastAPI AI Service (Port `8000`)

Open **Terminal 1**:

```powershell
cd C:\Users\Oviya\OneDrive\Desktop\metro\metro-intelligence\ai-service
.\venv\Scripts\python.exe -m uvicorn app:app --host 0.0.0.0 --port 8000
```

Verify health in a browser or PowerShell:

- URL: `http://localhost:8000/health`
- Interactive API docs: `http://localhost:8000/docs`
- Expected: Both `rf-v1-synthetic` (failure prediction) and `demand-rf-v1-synthetic` (demand forecast) loaded.

### Step 3: Start Spring Boot Backend (Port `8080`)

Open **Terminal 2**:

```powershell
cd C:\Users\Oviya\OneDrive\Desktop\metro\metro-intelligence\backend
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
$env:DB_PASSWORD="<your-mysql-password>"
C:\Maven\apache-maven-3.9.11\bin\mvn spring-boot:run
```

On first startup, `NetworkSeedRunner` automatically and idempotently seeds:
- **2 Metro Lines:** Blue Line (`BLUE`), Red Line (`RED`)
- **12 Stations:** `BL-01..BL-06`, `RD-01..RD-06` (`BL-03`/`RD-03` linked at `HUB_CENTRAL`)
- **11 Route Connections:** 10 track segments + 1 transfer link
- **12 Trains:** 10 active (`B-01..B-05`, `R-01..R-05`) + 2 standby (`SP-01`, `SP-02`)

Verify backend: `http://localhost:8080/api/network`

### Step 4: Start React Frontend (Port `5173`)

Open **Terminal 3**:

```powershell
cd C:\Users\Oviya\OneDrive\Desktop\metro\metro-intelligence\frontend
npm run dev
```

Open your browser at: **`http://localhost:5173`**

---

## 5. Localhost URLs & Ports Summary

| Service | URL | Port | Purpose |
| --- | --- | --- | --- |
| **React Frontend** | `http://localhost:5173` | `5173` | MetroMind Operations Control Center UI |
| **Spring Boot API** | `http://localhost:8080/api` | `8080` | Core simulation, topology, alerts, analytics, optimization |
| **FastAPI AI Service** | `http://localhost:8000` | `8000` | Random Forest failure detection & demand forecasting |
| **FastAPI Swagger UI** | `http://localhost:8000/docs` | `8000` | Test ML endpoints directly |
| **MySQL 8 Database** | `localhost:3306/metro_intelligence` | `3306` | Persistent storage (14 tables) |

---

## 6. Navigating Every Sidebar Page

1. **Control Home** — Professional entrance page featuring local architectural metro scenes, live network readiness metrics, Blue/Red line fleet snapshot, and quick navigation cards into every operational module.
2. **Overview** — Executive KPI cards (Active Trains, Total Stations, Passenger Count, Avg Waiting Time, Active Disruptions, High-Risk Trains), Passenger Flow trend, Train Status donut chart, Station Crowding bar chart, Active Alerts, compact Live Train Overview table, and network map preview.
3. **Live Network** — Full Blue & Red line interactive SVG schematic with collision-free interchange labels, live train markers, complete **Live Train Overview & Health** table (line, status, segment progress, occupancy/capacity, risk, disruptions, sensor health), and Station Crowding chart/table.
4. **Simulation** — Playback controls (`Start Simulation`, `Pause`, `Advance +1 Tick`, `+5 Ticks`), scenario profiles (`NORMAL`, `PEAK_HOUR`, `BREAKDOWN`), dropdown-based **Disruption Injection** (`Trigger Breakdown`), active disruption **Resolve** buttons, and passenger/occupancy/waiting-time trend charts.
5. **Predictive Maintenance** — Editable 6-feature diagnostic batch form (`motorTempC`, `brakePressureBar`, `vibrationMmS`, `doorFaultCount`, `mileageKm`, `hoursSinceMaintenance`) calling `POST /api/maintenance/failure-batch`. Displays **Horizon: Next 60 simulated minutes**, failure probabilities, `LOW`/`MEDIUM`/`HIGH` risk levels, top contributing factors, rule-based **Maintenance Recommendations**, Train-Wise Risk Comparison, Sensor Readings vs. synthetic normal baseline (`train_model.py`), and maintenance alerts.
6. **Optimization** — Deterministic headway & standby train optimization (`BLUE`/`RED`). Includes **Preview Optimization**, **Apply Plan**, Current vs. Recommended Operating Plan, Feasibility Status, Capacity Shortage warning, Objective Score & Formula Breakdown (`J(k,h)`), **Projected 30-Min Lookahead KPIs** (clearly labeled as model projections), **Actual Measured Before/After KPI Comparison** table, and Standby Train depot recommendations.
7. **Analytics** — Observed Passenger Flow, Train Occupancy, Waiting Time, **Denied Boardings & Crowding Trend**, **Station Passenger Demand Forecast (15 / 30 / 60 min)** (`PYTHON_ML` or `JAVA_FALLBACK`), Station-Wise Passenger Distribution, and Station Boarding & Queue Throughput table.

> **Top Bar Toggle (`Live API` | `Sample Preview`):** `Live API` connects strictly to Spring Boot + MySQL + FastAPI. `Sample Preview` shows an isolated synthetic demo dataset for offline presentation — it **never** mixes mock values with live backend data.

### Current Implemented Application Screenshots

- **Overview Control Center:** `docs/screenshots/01-overview.png`
- **Live Metro Network Map:** `docs/screenshots/02-live-network-map.png`
- **Station Crowding & Train Positions:** `docs/screenshots/03-train-positions.png`
- **Simulation Trends:** `docs/screenshots/04-simulation-charts.png`
- **Simulation Playback & Disruptions:** `docs/screenshots/05-simulation-controls.png`
- **Predictive Maintenance:** `docs/screenshots/06-predictive-maintenance.png`
- **Schedule & Capacity Optimization:** `docs/screenshots/07-optimization.png`
- **Standby Train Recommendations:** `docs/screenshots/08-optimization-standby.png`
- **Analytics & ML Demand Forecast:** `docs/screenshots/09-analytics-forecast.png`
- **Station-Wise Passenger Distribution:** `docs/screenshots/10-analytics-distribution.png`

*(Note: Screenshots captured from the previous live run before the Control Home entrance page, SVG interchange label fix, Train Overview table, and Optimization formula card were added; run `npm run dev` to view the updated UI live.)*

---

## 7. Common Workflows

### Start and Control a Simulation
1. Open **Simulation** in the sidebar.
2. Click **Start Simulation** (auto-ticks every 3 seconds) or **Advance +1 Tick** / **+5 Ticks** for manual stepping.
3. Click **Peak Hour** to observe higher arrival rates and crowding, or **Train Breakdown** to trigger disruption handling.
4. Click **Pause** to freeze playback (calls `POST /api/simulation/{runId}/pause`).

### Inject and Resolve Disruptions
1. On **Simulation**, scroll to **Disruption Injection**.
2. Choose a real **Train Code** (e.g., `B-02`) and **Station Code** (e.g., `BL-03`) from the dropdowns.
3. Click **Trigger Breakdown** (`POST /api/disruptions`). Active disruptions appear below and generate alerts.
4. Click **Resolve** next to an active disruption (`POST /api/disruptions/{id}/resolve`) to clear it and record the resolution timestamp.

### Run Predictive Maintenance & View Sensor Readings
1. Open **Predictive Maintenance**.
2. Review or edit the 6 sensor inputs (`Motor Temp °C`, `Brake bar`, `Vibration mm/s`, `Door Faults`, `Mileage km`, `Maint. Hrs`). Use **Add Train** to add rows from fleet codes.
3. Click **Run Prediction** (`POST /api/maintenance/failure-batch`).
4. Inspect `modelSource` (`FASTAPI_ML` when Python is live, `JAVA_FALLBACK` if Python is offline/503), `LOW`/`MEDIUM`/`HIGH` risk levels, top factors, rule-based maintenance recommendations, and the baseline comparison table.

### Run Passenger Demand Forecasting
1. Open **Analytics**.
2. Locate **Station Passenger Demand Forecast (15 / 30 / 60 min)**.
3. Pick any station from the dropdown and click **Load Forecast**.
4. Compare **Actual Observed Queue (Now)** against **Predicted Arrivals (ML)** and **Total Forecast Demand (ML)** along with `MAE`, `RMSE`, and `R²` evaluation metrics.

### Preview, Apply Optimization & View Actual Before/After KPIs
1. Open **Optimization**.
2. Select **Blue Line** or **Red Line** and click **Preview Optimization**.
3. Review the **Current vs. Recommended Operating Plan**, **Capacity Shortage Warning** (if applicable), **Objective Score & Formula Breakdown**, and **Projected 30-Min Lookahead KPIs**.
4. Click **Apply Recommendation** (sends `stateVersion` to prevent stale previews).
5. Advance the simulation by 1+ ticks on **Simulation** (or keep auto-play running), then return and click **Refresh Comparison** to inspect **Actual Measured Before / After** deltas and safe percentage improvements.

---

## 8. Running Automated Tests & Production Build

```powershell
# Frontend production build
npm --prefix metro-intelligence/frontend run build

# Python AI service tests (11 tests)
metro-intelligence\ai-service\venv\Scripts\python.exe -m unittest discover -s metro-intelligence\ai-service\tests -v

# Java 21 Spring Boot Maven tests (28 tests, H2 MySQL mode)
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
C:\Maven\apache-maven-3.9.11\bin\mvn -f metro-intelligence/backend/pom.xml -o test
```

---

## 9. Troubleshooting Common Errors

| Issue | Likely Cause | Fix |
| --- | --- | --- |
| **API Unreachable** badge in TopBar | Spring Boot (`8080`) not running or CORS mismatch | Start Spring Boot on port `8080`; access UI from `http://localhost:5173`. |
| **HTTP 503 / `JAVA_FALLBACK`** on predictions | Python FastAPI (`8000`) stopped or `.joblib` artifact missing | Start FastAPI on port `8000` or re-run `scripts/train_model.py` / `scripts/train_demand_model.py`. |
| **MySQL Access Denied / Connection Refused** | MySQL service stopped or wrong `DB_PASSWORD` | Start `MySQL80`, verify DB `metro_intelligence`, and set `$env:DB_PASSWORD`. |
| **Maven fails with Java 17 / unsupported class version** | Default shell `JAVA_HOME` points to JDK 17 | Run `$env:JAVA_HOME="C:\Program Files\Java\jdk-21"` before `mvn`. |
| **HTTP 409 Conflict on Optimization Apply** | Simulation ticked after preview was generated (stale preview) | Click **Preview Optimization** again to refresh `stateVersion`, then apply. |
| **HTTP 404 on `/api/simulation/...`** | Old Spring Boot JAR still holding port `8080` | Stop old Java process (`Stop-Process -Id <PID>`) and restart Spring Boot. |
| **PowerShell `&&` syntax error** | Windows PowerShell 5.1 does not support `&&` | Use `;` between commands instead. |

---

## 10. Stopping All Services Safely

1. In each active terminal (**Frontend**, **Spring Boot**, **FastAPI**), press **`Ctrl + C`** and confirm termination (`Y`).
2. Confirm ports are released (optional):

```powershell
Get-NetTCPConnection -LocalPort 5173,8080,8000 -State Listen -ErrorAction SilentlyContinue |
  Select-Object LocalPort, OwningProcess
```

3. Leave **MySQL 8** running, or stop it cleanly if desired:

```powershell
Stop-Service MySQL80
```
