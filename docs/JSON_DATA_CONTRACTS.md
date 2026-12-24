# Shared JSON Integration Contracts

> **Single Source of Truth:** React (`frontend`), Spring Boot (`backend`), and FastAPI (`ai-service`) MUST adhere strictly to the field names, types, and enum values below.
> **Naming Rule:** `camelCase` for **all** JSON fields everywhere (including FastAPI Pydantic schemas).
> **Enum Rule:** `UPPER_SNAKE_CASE` strings.

---

## Shared Enums

| Enum | Allowed Values |
|---|---|
| `lineCode` | `BLUE`, `RED` |
| `scenario` | `NORMAL`, `PEAK_HOUR`, `BREAKDOWN` |
| `runStatus` | `CREATED`, `RUNNING`, `PAUSED`, `COMPLETED` |
| `trainStatus` | `ACTIVE`, `BOARDING`, `DELAYED`, `STANDBY`, `DISABLED`, `MAINTENANCE` |
| `direction` | `FORWARD`, `REVERSE` |
| `connectionType` | `TRACK`, `TRANSFER` |
| `riskLevel` | `LOW`, `MEDIUM`, `HIGH` |
| `modelSource` | `FASTAPI_ML`, `JAVA_FALLBACK` |
| `disruptionType` | `TRAIN_BREAKDOWN`, `PASSENGER_SURGE`, `SPEED_RESTRICTION` |
| `disruptionSeverity` | `LOW`, `MEDIUM`, `HIGH` |
| `alertType` | `PREDICTIVE_FAILURE`, `OVERCROWDING`, `BREAKDOWN`, `OPTIMIZATION_APPLIED` |
| `alertSeverity` | `INFO`, `WARNING`, `CRITICAL` |
| `optimizationStatus` | `PREVIEW`, `APPLIED`, `DISMISSED` |

---

## 1. Metro Network
```json
{
  "lines": [ /* MetroLine[] */ ],
  "stations": [ /* StationInfo[] */ ],
  "routeConnections": [ /* RouteConnection[] */ ],
  "trains": [ /* TrainInfo[] */ ]
}
```

## 2. Train Information (`TrainInfo`)
```json
{
  "id": 2,
  "trainCode": "B-02",
  "lineCode": "BLUE",
  "capacity": 300,
  "isStandby": false,
  "status": "ACTIVE",
  "currentStationCode": "BL-03",
  "nextStationCode": "BL-04",
  "direction": "FORWARD",
  "progressPct": 45.0,
  "onboardPassengers": 215,
  "loadFactorPct": 71.7,
  "delayMin": 0.0,
  "failureProbability": 0.184,
  "riskLevel": "LOW"
}
```

## 3. Station Information (`StationInfo`)
```json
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
```

## 4. Passenger Queue (`PassengerQueue`)
```json
{
  "stationId": 3,
  "stationCode": "BL-03",
  "stationName": "Central Interchange",
  "lineCode": "BLUE",
  "waitingPassengers": 195,
  "platformCapacity": 400,
  "arrivedThisTick": 42,
  "boardedThisTick": 35,
  "alightedThisTick": 24,
  "deniedBoardings": 0,
  "crowdingPct": 48.8,
  "avgWaitMin": 3.0
}
```

## 5. Simulation Tick (`TickRequest` / `TickResponse`)
**Request:**
```json
{
  "steps": 1
}
```
**Response:**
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

## 6. Simulation State (`SimulationState`)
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
  "kpis": { /* KpiSnapshot */ },
  "passengerQueues": [ /* PassengerQueue[] */ ],
  "trains": [ /* TrainInfo[] */ ],
  "activeDisruptions": [ /* DisruptionEvent[] */ ],
  "recentAlerts": [ /* Alert[] */ ]
}
```

## 7. Train Telemetry (`TrainTelemetry`)
Shared verbatim between Spring Boot and Python FastAPI.
```json
{
  "trainCode": "B-02",
  "lineCode": "BLUE",
  "motorTempC": 96.4,
  "brakePressureBar": 5.1,
  "vibrationMmS": 7.8,
  "doorFaultCount": 4,
  "mileageKm": 48250.5,
  "hoursSinceMaintenance": 312.0
}
```

## 8. ML Failure Prediction (`FailurePrediction`)
Shared verbatim between Python FastAPI and Spring Boot.
```json
{
  "trainCode": "B-02",
  "failureProbability": 0.782,
  "riskLevel": "HIGH",
  "modelSource": "FASTAPI_ML",
  "modelVersion": "rf-v1-synthetic",
  "topFactors": [
    "Elevated motor temperature",
    "High vibration reading",
    "Low brake pressure"
  ]
}
```

## 9. Disruption Event (`DisruptionEvent`)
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

## 10. Optimization Recommendation (`OptimizationRecommendation`)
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
  "kpiComparison": { /* KpiComparison */ },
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

## 11. Before/After KPI Comparison (`KpiComparison`)
```json
{
  "beforeAvgWaitMin": 7.4,
  "afterAvgWaitMin": 4.1,
  "waitReductionPct": 44.6,
  "beforeMaxLoadPct": 100.0,
  "afterMaxLoadPct": 78.3,
  "beforeDeniedBoardings": 42,
  "afterDeniedBoardings": 0
}
```

---

## Type Compatibility Matrix

| JSON Type | Java 21 | Python (Pydantic v2) | JavaScript / React |
|---|---|---|---|
| Integer (`tick`, `capacity`, `count`) | `int` / `Integer` / `Long` | `int` | `number` |
| Decimal (`probability`, `temp`, `pct`) | `double` / `Double` | `float` | `number` |
| String (`code`, `enum`, `timestamp`) | `String` / `enum` | `str` / `Literal` | `string` |
| Boolean (`isActive`, `isStandby`) | `boolean` / `Boolean` | `bool` | `boolean` |
| Nullable (`tickResolved`, `stationCode`) | nullable reference | `Optional[T] = None` | `T \| null` |
