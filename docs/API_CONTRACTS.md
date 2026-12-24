# REST API Contracts — Spring Boot Backend

> **Base URL:** `http://localhost:8080/api`
> **Content-Type:** `application/json`
> **Field Naming:** `camelCase` across all requests and responses.
> **Validation:** Spring Validation returns standard `400 Bad Request` JSON error payloads (see bottom).

---

## Endpoint Summary

| # | Method | Path | Purpose |
|---|---|---|---|
| 1 | `GET` | `/api/network` | Return static network topology (lines, stations, connections, trains) |
| 2 | `POST` | `/api/simulation/runs` | Create and initialize a new simulation run |
| 3 | `POST` | `/api/simulation/runs/{runId}/tick` | Advance simulation by 1 or more discrete ticks |
| 4 | `GET` | `/api/simulation/runs/{runId}/state` | Retrieve current full dashboard state for a run |
| 5 | `POST` | `/api/simulation/runs/{runId}/scenario` | Switch scenario (`NORMAL`, `PEAK_HOUR`, `BREAKDOWN`) |
| 6 | `POST` | `/api/disruptions` | Inject a disruption (breakdown, surge, speed restriction) |
| 7 | `POST` | `/api/disruptions/{id}/resolve` | Resolve an active disruption and restore service |
| 8 | `POST` | `/api/maintenance/failure-batch` | Trigger failure risk evaluation for a run's latest telemetry |
| 9 | `GET` | `/api/alerts` | List alerts for a run (optionally filtered by acknowledged/severity) |
| 10 | `POST` | `/api/optimization/preview` | Compute candidate optimization plan without modifying live state |
| 11 | `POST` | `/api/optimization/apply` | Apply a previewed optimization plan to the active run |
| 12 | `GET` | `/api/analytics/timeseries` | Return per-tick KPI series for charts and before/after comparisons |

---

## 1. `GET /api/network`

- **Purpose:** Supplies static topology so the frontend can draw the SVG map and populate dropdowns.
- **Request:** None
- **Status Codes:** `200 OK`
- **Response JSON (`200 OK`):**
```json
{
  "lines": [
    {
      "id": 1,
      "code": "BLUE",
      "name": "Blue Line",
      "colorHex": "#2563EB",
      "baseHeadwayMin": 6.0,
      "minHeadwayMin": 2.0,
      "maxHeadwayMin": 10.0,
      "roundTripMin": 36.0
    }
  ],
  "stations": [
    {
      "id": 3,
      "lineId": 1,
      "lineCode": "BLUE",
      "stationCode": "BL-03",
      "name": "Central Interchange",
      "sequenceOrder": 3,
      "platformCapacity": 400,
      "baseArrivalRate": 22.0,
      "isInterchange": true,
      "interchangeGroup": "HUB_CENTRAL",
      "mapX": 420,
      "mapY": 240
    }
  ],
  "routeConnections": [
    {
      "id": 1,
      "lineCode": "BLUE",
      "fromStationCode": "BL-02",
      "toStationCode": "BL-03",
      "connectionType": "TRACK",
      "travelTimeMin": 3.0,
      "distanceKm": 1.8,
      "isBlocked": false
    }
  ],
  "trains": [
    {
      "id": 1,
      "trainCode": "B-01",
      "lineCode": "BLUE",
      "capacity": 300,
      "isStandby": false,
      "defaultStatus": "ACTIVE"
    }
  ]
}
```

---

## 2. `POST /api/simulation/runs`

- **Purpose:** Creates a new `simulation_runs` record and initializes tick `0` train positions and empty passenger queues.
- **Status Codes:** `201 Created`, `400 Bad Request`
- **Request JSON:**
```json
{
  "name": "Morning Peak Demo",
  "scenario": "NORMAL",
  "simStartTime": "08:00"
}
```
- **Response JSON (`201 Created`):**
```json
{
  "runId": 1,
  "name": "Morning Peak Demo",
  "scenario": "NORMAL",
  "status": "CREATED",
  "currentTick": 0,
  "simClockTime": "08:00",
  "blueHeadwayMin": 6.0,
  "redHeadwayMin": 6.0,
  "createdAt": "2026-12-23T13:30:00Z"
}
```

---

## 3. `POST /api/simulation/runs/{runId}/tick`

- **Purpose:** Advances the simulation by `steps` discrete minutes (defaults to `1`, validated `1..60`). Each tick executes arrivals → movement → alighting/boarding → telemetry → failure evaluation → KPI snapshot.
- **Status Codes:** `200 OK`, `400 Bad Request`, `404 Not Found`
- **Request JSON:**
```json
{
  "steps": 1
}
```
- **Response JSON (`200 OK`):**
```json
{
  "runId": 1,
  "previousTick": 14,
  "currentTick": 15,
  "stepsExecuted": 1,
  "simClockTime": "08:15",
  "scenario": "PEAK_HOUR",
  "newAlertsCount": 1,
  "modelSource": "FASTAPI_ML",
  "kpis": {
    "avgWaitTimeMin": 7.4,
    "maxTrainLoadPct": 100.0,
    "avgTrainLoadPct": 84.2,
    "avgCrowdingPct": 68.5,
    "totalWaitingPassengers": 945,
    "deniedBoardingsTick": 18,
    "deniedBoardingsTotal": 42,
    "activeDisruptions": 0,
    "highRiskTrains": 1
  }
}
```

---

## 4. `GET /api/simulation/runs/{runId}/state`

- **Purpose:** Primary snapshot polled by the React Control Center every 2–3 seconds.
- **Status Codes:** `200 OK`, `404 Not Found`
- **Request:** Path parameter `runId`
- **Response JSON (`200 OK`):**
```json
{
  "runId": 1,
  "name": "Morning Peak Demo",
  "scenario": "PEAK_HOUR",
  "status": "RUNNING",
  "currentTick": 15,
  "simClockTime": "08:15",
  "blueHeadwayMin": 6.0,
  "redHeadwayMin": 6.0,
  "kpis": {
    "avgWaitTimeMin": 7.4,
    "maxTrainLoadPct": 100.0,
    "avgTrainLoadPct": 84.2,
    "avgCrowdingPct": 68.5,
    "totalWaitingPassengers": 945,
    "deniedBoardingsTick": 18,
    "deniedBoardingsTotal": 42,
    "activeDisruptions": 0,
    "highRiskTrains": 1
  },
  "passengerQueues": [
    {
      "stationId": 3,
      "stationCode": "BL-03",
      "stationName": "Central Interchange",
      "lineCode": "BLUE",
      "waitingPassengers": 318,
      "platformCapacity": 400,
      "arrivedThisTick": 48,
      "boardedThisTick": 30,
      "alightedThisTick": 25,
      "deniedBoardings": 18,
      "crowdingPct": 79.5,
      "avgWaitMin": 9.2
    }
  ],
  "trains": [
    {
      "trainId": 2,
      "trainCode": "B-02",
      "lineCode": "BLUE",
      "status": "DELAYED",
      "isStandby": false,
      "currentStationCode": "BL-03",
      "nextStationCode": "BL-04",
      "direction": "FORWARD",
      "progressPct": 45.0,
      "onboardPassengers": 298,
      "capacity": 300,
      "loadFactorPct": 99.3,
      "delayMin": 3.0,
      "failureProbability": 0.782,
      "riskLevel": "HIGH"
    }
  ],
  "activeDisruptions": [],
  "recentAlerts": []
}
```

---

## 5. `POST /api/simulation/runs/{runId}/scenario`

- **Purpose:** Switches active demand/operation scenario mid-run without resetting history.
- **Status Codes:** `200 OK`, `400 Bad Request`, `404 Not Found`
- **Request JSON:**
```json
{
  "scenario": "PEAK_HOUR"
}
```
- **Response JSON (`200 OK`):**
```json
{
  "runId": 1,
  "previousScenario": "NORMAL",
  "scenario": "PEAK_HOUR",
  "currentTick": 15,
  "simClockTime": "08:15",
  "message": "Scenario switched to PEAK_HOUR"
}
```

---

## 6. `POST /api/disruptions`

- **Purpose:** Injects a simulated disruption (`TRAIN_BREAKDOWN`, `PASSENGER_SURGE`, or `SPEED_RESTRICTION`) and emits a corresponding alert.
- **Status Codes:** `201 Created`, `400 Bad Request`, `404 Not Found`
- **Request JSON:**
```json
{
  "runId": 1,
  "disruptionType": "TRAIN_BREAKDOWN",
  "severity": "HIGH",
  "trainCode": "B-02",
  "stationCode": "BL-03",
  "description": "Simulated traction fault at Central Interchange"
}
```
- **Response JSON (`201 Created`):**
```json
{
  "id": 5,
  "runId": 1,
  "disruptionType": "TRAIN_BREAKDOWN",
  "severity": "HIGH",
  "trainCode": "B-02",
  "stationCode": "BL-03",
  "tickStarted": 15,
  "tickResolved": null,
  "isActive": true,
  "description": "Simulated traction fault at Central Interchange"
}
```

---

## 7. `POST /api/disruptions/{id}/resolve`

- **Purpose:** Resolves an active disruption, unblocks affected route edges, and restores train status to `ACTIVE`.
- **Status Codes:** `200 OK`, `404 Not Found`, `409 Conflict` (already resolved)
- **Request JSON:** `{}` (optional empty body)
- **Response JSON (`200 OK`):**
```json
{
  "id": 5,
  "runId": 1,
  "isActive": false,
  "tickStarted": 15,
  "tickResolved": 24,
  "restoredTrainCode": "B-02",
  "message": "Disruption resolved and service restored"
}
```

---

## 8. `POST /api/maintenance/failure-batch`

- **Purpose:** Evaluates failure risk for all (or specified) trains using latest telemetry via FastAPI `POST /predict/failure-batch`, falling back to Java rules if FastAPI is unavailable. Persists `failure_predictions` and raises `PREDICTIVE_FAILURE` alerts for `HIGH` risk.
- **Status Codes:** `200 OK`, `400 Bad Request`, `404 Not Found`
- **Request JSON:**
```json
{
  "runId": 1,
  "trainCodes": ["B-01", "B-02", "R-01"]
}
```
*(If `trainCodes` is omitted or empty, evaluates all trains in the run.)*
- **Response JSON (`200 OK`):**
```json
{
  "runId": 1,
  "tick": 15,
  "modelSource": "FASTAPI_ML",
  "modelVersion": "rf-v1-synthetic",
  "predictions": [
    {
      "trainCode": "B-02",
      "lineCode": "BLUE",
      "telemetry": {
        "motorTempC": 96.4,
        "brakePressureBar": 5.1,
        "vibrationMmS": 7.8,
        "doorFaultCount": 4,
        "mileageKm": 48250.5,
        "hoursSinceMaintenance": 312.0
      },
      "failureProbability": 0.782,
      "riskLevel": "HIGH",
      "topFactors": [
        "Elevated motor temperature",
        "High vibration reading",
        "Low brake pressure"
      ]
    }
  ]
}
```

---

## 9. `GET /api/alerts`

- **Purpose:** Retrieves alerts for a simulation run.
- **Query Parameters:**
  - `runId` (required, `Long`)
  - `acknowledged` (optional, `Boolean`)
  - `severity` (optional, `INFO` | `WARNING` | `CRITICAL`)
- **Status Codes:** `200 OK`, `400 Bad Request`
- **Response JSON (`200 OK`):**
```json
{
  "runId": 1,
  "count": 2,
  "alerts": [
    {
      "id": 11,
      "runId": 1,
      "tick": 15,
      "alertType": "PREDICTIVE_FAILURE",
      "severity": "CRITICAL",
      "entityType": "TRAIN",
      "entityRef": "B-02",
      "message": "Train B-02 predicted failure risk 78.2% (HIGH)",
      "acknowledged": false,
      "createdAt": "2026-12-23T13:45:00Z"
    }
  ]
}
```

---

## 10. `POST /api/optimization/preview`

- **Purpose:** Runs deterministic optimization calculations and returns a **PREVIEW** recommendation with projected before/after KPIs. Does **not** alter the live simulation.
- **Status Codes:** `200 OK`, `400 Bad Request`, `404 Not Found`
- **Request JSON:**
```json
{
  "runId": 1,
  "lineCode": "BLUE",
  "horizonTicks": 30,
  "targetLoadFactor": 0.80
}
```
- **Response JSON (`200 OK`):**
```json
{
  "optimizationId": 4,
  "runId": 1,
  "lineCode": "BLUE",
  "tick": 15,
  "status": "PREVIEW",
  "triggerReason": "PEAK_CROWDING",
  "currentHeadwayMin": 6.0,
  "recommendedHeadwayMin": 3.5,
  "standbyTrainsToDeploy": 1,
  "costScoreBefore": 62.45,
  "costScoreAfter": 19.82,
  "actionSummary": "Reduce Blue Line headway from 6.0 to 3.5 min and deploy 1 standby train (SP-01).",
  "kpiComparison": {
    "beforeAvgWaitMin": 7.4,
    "afterAvgWaitMin": 4.1,
    "waitReductionPct": 44.6,
    "beforeMaxLoadPct": 100.0,
    "afterMaxLoadPct": 78.3,
    "beforeDeniedBoardings": 42,
    "afterDeniedBoardings": 0
  },
  "formulaBreakdown": {
    "peakArrivalRatePerMin": 68.0,
    "trainCapacity": 300,
    "targetLoadFactor": 0.80,
    "capacityHeadwayMin": 3.53,
    "fleetMinHeadwayMin": 6.00,
    "healthyActiveTrains": 5,
    "standbyAvailable": 1,
    "roundTripMin": 36.0
  }
}
```

---

## 11. `POST /api/optimization/apply`

- **Purpose:** Commits a `PREVIEW` optimization plan to the live run: updates target line headway, deploys specified standby train(s), marks `optimization_results.status = APPLIED`, and logs an `OPTIMIZATION_APPLIED` alert.
- **Status Codes:** `200 OK`, `404 Not Found`, `409 Conflict` (already applied/dismissed)
- **Request JSON:**
```json
{
  "runId": 1,
  "optimizationId": 4
}
```
- **Response JSON (`200 OK`):**
```json
{
  "optimizationId": 4,
  "runId": 1,
  "lineCode": "BLUE",
  "status": "APPLIED",
  "appliedHeadwayMin": 3.5,
  "deployedStandbyTrains": ["SP-01"],
  "appliedAtTick": 15,
  "message": "Optimization plan applied to Blue Line"
}
```

---

## 12. `GET /api/analytics/timeseries`

- **Purpose:** Returns ordered per-tick KPI points for Recharts line/area charts and highlights ticks where optimization was applied.
- **Query Parameters:**
  - `runId` (required, `Long`)
  - `lastTicks` (optional, `Integer`, default `60`, max `300`)
- **Status Codes:** `200 OK`, `400 Bad Request`, `404 Not Found`
- **Response JSON (`200 OK`):**
```json
{
  "runId": 1,
  "points": [
    {
      "tick": 14,
      "simClockTime": "08:14",
      "scenario": "PEAK_HOUR",
      "avgWaitTimeMin": 7.1,
      "maxTrainLoadPct": 98.7,
      "avgTrainLoadPct": 82.0,
      "avgCrowdingPct": 65.4,
      "totalWaitingPassengers": 890,
      "deniedBoardingsTick": 12,
      "deniedBoardingsTotal": 24,
      "activeDisruptions": 0,
      "highRiskTrains": 1,
      "optimizationApplied": false
    },
    {
      "tick": 15,
      "simClockTime": "08:15",
      "scenario": "PEAK_HOUR",
      "avgWaitTimeMin": 7.4,
      "maxTrainLoadPct": 100.0,
      "avgTrainLoadPct": 84.2,
      "avgCrowdingPct": 68.5,
      "totalWaitingPassengers": 945,
      "deniedBoardingsTick": 18,
      "deniedBoardingsTotal": 42,
      "activeDisruptions": 0,
      "highRiskTrains": 1,
      "optimizationApplied": true
    }
  ]
}
```

---

## Standard Error Response Format

Returned for `400`, `404`, `409`, and `500`:
```json
{
  "timestamp": "2026-12-23T13:45:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "scenario must be one of NORMAL, PEAK_HOUR, BREAKDOWN",
  "path": "/api/simulation/runs/1/scenario"
}
```
