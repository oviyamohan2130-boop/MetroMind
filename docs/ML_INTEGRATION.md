# AI/ML Integration Contract — Python FastAPI + Scikit-learn

> **Disclaimer:** Training data generated in later milestones will be **100% synthetic** simulation data created for hackathon prototyping. It does **NOT** represent actual Chennai Metro or real railway failure statistics.
> **Current Phase (Hour 0–2):** Only the contract and FastAPI skeleton exist. The final `RandomForestClassifier` model will be trained in Hour 2–6.

---

## 1. Service Connection Details

| Property | Value |
|---|---|
| **Base URL** | `http://localhost:8000` (configured via `AI_SERVICE_URL` in Spring Boot) |
| **Health Endpoint** | `GET /health` |
| **Prediction Endpoint** | `POST /predict/failure-batch` |
| **HTTP Client (Java)** | Spring `RestClient` inside `FailureClientService` |
| **Timeout** | `2000 ms` connect + read timeout |
| **Model Persistence** | `joblib.load("models/failure_rf_model.joblib")` at FastAPI startup |

---

## 2. ML Data Flow Diagram (Mermaid)

```mermaid
sequenceDiagram
    participant Sim as SimulationService (Java)
    participant FC as FailureClientService (Java)
    participant FA as FastAPI Service (Python :8000)
    participant RF as RandomForestClassifier (.joblib)
    participant DB as MySQL (failure_predictions)

    Sim->>FC: evaluateBatch(runId, tick, telemetryList)
    FC->>FA: POST /predict/failure-batch (JSON, 2s timeout)
    alt FastAPI Available & Model Loaded
        FA->>RF: predict_proba(featureMatrix)
        RF-->>FA: probabilities [0.0..1.0]
        FA-->>FC: 200 OK { modelSource: "FASTAPI_ML", predictions: [...] }
    else Timeout / Connection Error / 503 Model Missing
        FC->>FC: applyDeterministicFallbackRules(telemetryList)
        Note over FC: modelSource = "JAVA_FALLBACK"
    end
    FC->>DB: Save failure_predictions + HIGH-risk alerts
    FC-->>Sim: Return List<FailurePrediction>
```

---

## 3. Required Sensor Features (Ordered Feature Vector)

The `RandomForestClassifier` expects these **6 numeric features in this exact order**:

| Index | Field Name (`camelCase`) | Unit | Normal Demo Range | Elevated / Fault Demo Range |
|---|---|---|---|---|
| 0 | `motorTempC` | °C | `55.0 – 75.0` | `85.0 – 110.0` |
| 1 | `brakePressureBar` | bar | `6.5 – 8.0` | `4.0 – 5.4` |
| 2 | `vibrationMmS` | mm/s | `1.0 – 3.0` | `5.5 – 9.5` |
| 3 | `doorFaultCount` | count | `0 – 1` | `3 – 8` |
| 4 | `mileageKm` | km | `5,000 – 35,000` | `45,000 – 90,000` |
| 5 | `hoursSinceMaintenance` | hours | `10 – 180` | `250 – 500` |

---

## 4. FastAPI Endpoint Contracts

### `GET /health`
- **Response (`200 OK`):**
```json
{
  "status": "ok",
  "service": "metro-ai-service",
  "modelLoaded": false,
  "modelVersion": "unloaded-skeleton"
}
```
*(After Hour 2–6 training, `modelLoaded` becomes `true` and `modelVersion` becomes `rf-v1-synthetic`.)*

### `POST /predict/failure-batch`

**Request JSON:**
```json
{
  "runId": 1,
  "tick": 15,
  "items": [
    {
      "trainCode": "B-01",
      "motorTempC": 68.2,
      "brakePressureBar": 7.3,
      "vibrationMmS": 1.9,
      "doorFaultCount": 0,
      "mileageKm": 18420.0,
      "hoursSinceMaintenance": 94.5
    },
    {
      "trainCode": "B-02",
      "motorTempC": 96.4,
      "brakePressureBar": 5.1,
      "vibrationMmS": 7.8,
      "doorFaultCount": 4,
      "mileageKm": 48250.5,
      "hoursSinceMaintenance": 312.0
    }
  ]
}
```

**Response JSON (`200 OK`):**
```json
{
  "modelSource": "FASTAPI_ML",
  "modelVersion": "rf-v1-synthetic",
  "predictions": [
    {
      "trainCode": "B-01",
      "failureProbability": 0.114,
      "riskLevel": "LOW",
      "topFactors": []
    },
    {
      "trainCode": "B-02",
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

**Error / Fallback Status Codes:**
- `422 Unprocessable Entity` — Missing or invalid sensor field types (Pydantic validation).
- `503 Service Unavailable` — Model `.joblib` file not loaded yet; triggers Java fallback cleanly.

---

## 5. Risk Classification Rules

Both FastAPI and Java fallback use identical thresholds:

| `failureProbability` Range | `riskLevel` | System Behavior |
|---|---|---|
| `< 0.40` | `LOW` | Normal operation |
| `0.40 <= p < 0.70` | `MEDIUM` | Highlight amber badge on Maintenance Dashboard |
| `>= 0.70` | `HIGH` | Red pulsing badge + create `PREDICTIVE_FAILURE` (`CRITICAL`) alert + suggest preventive standby swap |

---

## 6. Model Loading Strategy (Joblib — Hour 2–6)

1. A separate training script (`ai-service/scripts/train_model.py`, built in Hour 2–6) generates synthetic labeled data with a fixed random seed (`random_state=42`), trains `RandomForestClassifier(n_estimators=100, class_weight="balanced", random_state=42)`, prints precision/recall/F1 on a holdout split, and saves `models/failure_rf_model.joblib`.
2. `app.py` loads `models/failure_rf_model.joblib` once during startup lifespan—never per request.
3. Prediction calls run `model.predict_proba(X)[:, 1]` over the entire batch in a single vectorized NumPy array.

---

## 7. Java Fallback Rules (`JAVA_FALLBACK`)

If FastAPI times out (>2s), refuses connection, or returns `5xx`, `FailureClientService` computes a transparent weighted score in Java:

```text
tempScore   = clamp((motorTempC - 70.0) / 35.0, 0, 1)        // weight 0.30
vibScore    = clamp((vibrationMmS - 2.5) / 6.0, 0, 1)        // weight 0.25
brakeScore  = clamp((6.8 - brakePressureBar) / 2.5, 0, 1)    // weight 0.20
doorScore   = clamp(doorFaultCount / 5.0, 0, 1)              // weight 0.15
maintScore  = clamp((hoursSinceMaintenance - 150) / 300, 0, 1) // weight 0.10

failureProbability = 0.30*tempScore + 0.25*vibScore + 0.20*brakeScore
                   + 0.15*doorScore + 0.10*maintScore
```

- Sets `modelSource = "JAVA_FALLBACK"` and `modelVersion = "rule-v1"`.
- Populates `topFactors` for any component score `>= 0.50`.
- Guarantees uninterrupted live demos even without Python running.
