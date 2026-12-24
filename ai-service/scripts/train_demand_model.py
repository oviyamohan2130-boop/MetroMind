"""Synthetic Metro Passenger Demand Forecasting Generator & RandomForestRegressor Pipeline.

DISCLAIMER:
All passenger flow records and target arrival counts generated here are 100% SYNTHETIC
demonstration data created for hackathon prototyping.
The trained model is NOT trained on real Chennai Metro ridership data and is NOT validated
for real-world transit planning or safety decisions.

Saves to a SEPARATE artifact (models/demand_rf_model.joblib) and NEVER overwrites
models/failure_rf_model.joblib.
"""

from __future__ import annotations

import json
import math
import os
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestRegressor
from sklearn.metrics import mean_absolute_error, mean_squared_error, r2_score
from sklearn.model_selection import train_test_split

BASE_DIR = Path(__file__).resolve().parent.parent
DEFAULT_MODEL_PATH = BASE_DIR / "models" / "demand_rf_model.joblib"
DEFAULT_DATASET_PATH = BASE_DIR / "models" / "synthetic_demand_dataset.csv"
DEFAULT_METRICS_PATH = BASE_DIR / "models" / "demand_evaluation_metrics.json"

MODEL_VERSION = "demand-rf-v1-synthetic"
RANDOM_STATE = 42
N_SAMPLES = 7200

# Station metadata matching NetworkSeedService.java (synthetic demo network).
STATION_CATALOG: dict[str, dict[str, float | int]] = {
    "BL-01": {"id": 1, "category": 0, "baseRate": 12.0},
    "BL-02": {"id": 2, "category": 2, "baseRate": 20.0},
    "BL-03": {"id": 3, "category": 2, "baseRate": 22.0},
    "BL-04": {"id": 4, "category": 1, "baseRate": 16.0},
    "BL-05": {"id": 5, "category": 1, "baseRate": 14.0},
    "BL-06": {"id": 6, "category": 0, "baseRate": 18.0},
    "RD-01": {"id": 7, "category": 0, "baseRate": 11.0},
    "RD-02": {"id": 8, "category": 1, "baseRate": 19.0},
    "RD-03": {"id": 9, "category": 2, "baseRate": 21.0},
    "RD-04": {"id": 10, "category": 1, "baseRate": 17.0},
    "RD-05": {"id": 11, "category": 1, "baseRate": 15.0},
    "RD-06": {"id": 12, "category": 0, "baseRate": 10.0},
}

SCENARIO_ENCODING = {"NORMAL": 0, "PEAK_HOUR": 1, "BREAKDOWN": 2}
FORECAST_INTERVALS = [15, 30, 60]

DEMAND_FEATURE_COLUMNS = [
    "stationId",
    "stationCategory",
    "hourOfDay",
    "dayOfWeek",
    "isWeekend",
    "currentWaitingPassengers",
    "recentArrivalRate",
    "recentBoardingRate",
    "recentDeniedBoardings",
    "scenarioCode",
    "previousDemand15m",
    "forecastIntervalMin",
]


def _hour_multiplier(hour: int, is_weekend: int) -> float:
    """Realistic diurnal commuter demand curve."""
    if is_weekend:
        if 10 <= hour <= 20:
            return 0.95
        if 7 <= hour <= 9 or 21 <= hour <= 22:
            return 0.65
        return 0.30

    if 7 <= hour <= 10:
        return 1.35  # Morning commute peak
    if 17 <= hour <= 20:
        return 1.40  # Evening commute peak
    if 11 <= hour <= 16:
        return 0.90  # Midday steady flow
    if 6 <= hour <= 6 or 21 <= hour <= 22:
        return 0.65  # Shoulder hours
    return 0.28      # Late night / early morning


def _scenario_multiplier(scenario: str, category: int) -> float:
    if scenario == "PEAK_HOUR":
        return 2.6 if category == 2 else 2.2
    if scenario == "BREAKDOWN":
        return 1.5 if category == 2 else 1.2
    return 1.0


def generate_synthetic_demand_dataset(
    n_samples: int = N_SAMPLES, random_state: int = RANDOM_STATE
) -> pd.DataFrame:
    rng = np.random.default_rng(random_state)
    station_codes = list(STATION_CATALOG.keys())
    scenarios = list(SCENARIO_ENCODING.keys())

    rows = []
    for _ in range(n_samples):
        code = station_codes[int(rng.integers(0, len(station_codes)))]
        meta = STATION_CATALOG[code]
        station_id = int(meta["id"])
        category = int(meta["category"])
        base_rate = float(meta["baseRate"])

        hour = int(rng.integers(0, 24))
        day_of_week = int(rng.integers(0, 7))
        is_weekend = 1 if day_of_week >= 5 else 0
        scenario = scenarios[int(rng.choice([0, 1, 2], p=[0.50, 0.32, 0.18]))]
        scenario_code = SCENARIO_ENCODING[scenario]
        interval = int(rng.choice(FORECAST_INTERVALS))

        hr_mult = _hour_multiplier(hour, is_weekend)
        sc_mult = _scenario_multiplier(scenario, category)

        # True expected per-minute arrival rate during this regime
        expected_rate = base_rate * hr_mult * sc_mult

        recent_arrival_rate = max(0.5, expected_rate * float(rng.normal(1.0, 0.10)))
        boarding_efficiency = float(rng.uniform(0.65, 1.02)) if scenario != "NORMAL" else float(rng.uniform(0.85, 1.05))
        recent_boarding_rate = max(0.0, min(recent_arrival_rate * 1.15, recent_arrival_rate * boarding_efficiency))
        waiting = int(max(0, round(recent_arrival_rate * float(rng.uniform(2.0, 12.0)) * (1.25 if scenario != "NORMAL" else 0.75))))
        denied = int(max(0, round(max(0.0, recent_arrival_rate - recent_boarding_rate) * float(rng.uniform(0.0, 5.0)))))
        prev_demand_15m = max(0.0, recent_arrival_rate * 15.0 * float(rng.normal(1.0, 0.08)))

        # Forecast target: passenger arrivals across the next intervalMinutes
        # Includes mild autocorrelation with recent observed rate + hub surge persistence + noise
        horizon_decay = 1.0 if interval == 15 else (0.97 if interval == 30 else 0.92)
        blended_rate = 0.60 * expected_rate + 0.30 * recent_arrival_rate + 0.10 * (prev_demand_15m / 15.0)
        noise = float(rng.normal(1.0, 0.06))
        target_arrivals = max(0.0, round(blended_rate * interval * horizon_decay * noise, 2))

        rows.append(
            {
                "stationId": station_id,
                "stationCategory": category,
                "hourOfDay": hour,
                "dayOfWeek": day_of_week,
                "isWeekend": is_weekend,
                "currentWaitingPassengers": waiting,
                "recentArrivalRate": round(recent_arrival_rate, 2),
                "recentBoardingRate": round(recent_boarding_rate, 2),
                "recentDeniedBoardings": denied,
                "scenarioCode": scenario_code,
                "previousDemand15m": round(prev_demand_15m, 2),
                "forecastIntervalMin": interval,
                "targetArrivals": target_arrivals,
            }
        )

    return pd.DataFrame(rows)


def train_and_evaluate(
    model_path: Path = DEFAULT_MODEL_PATH,
    dataset_path: Path = DEFAULT_DATASET_PATH,
    metrics_path: Path = DEFAULT_METRICS_PATH,
) -> dict:
    df = generate_synthetic_demand_dataset()
    model_path.parent.mkdir(parents=True, exist_ok=True)
    df.to_csv(dataset_path, index=False)

    X = df[DEMAND_FEATURE_COLUMNS]
    y = df["targetArrivals"]

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.20, random_state=RANDOM_STATE
    )

    model = RandomForestRegressor(
        n_estimators=150,
        max_depth=16,
        min_samples_leaf=3,
        random_state=RANDOM_STATE,
        n_jobs=-1,
    )
    model.fit(X_train, y_train)

    y_pred = np.maximum(0.0, model.predict(X_test))

    mae = float(mean_absolute_error(y_test, y_pred))
    rmse = float(math.sqrt(mean_squared_error(y_test, y_pred)))
    r2 = float(r2_score(y_test, y_pred))

    per_interval = {}
    for interval in FORECAST_INTERVALS:
        mask = X_test["forecastIntervalMin"] == interval
        if mask.any():
            per_interval[str(interval)] = {
                "mae": round(float(mean_absolute_error(y_test[mask], y_pred[mask])), 3),
                "rmse": round(float(math.sqrt(mean_squared_error(y_test[mask], y_pred[mask]))), 3),
                "r2Score": round(float(r2_score(y_test[mask], y_pred[mask])), 4),
                "samples": int(mask.sum()),
            }

    metrics = {
        "mae": round(mae, 3),
        "rmse": round(rmse, 3),
        "r2Score": round(r2, 4),
    }

    artifact = {
        "model": model,
        "featureColumns": DEMAND_FEATURE_COLUMNS,
        "modelVersion": MODEL_VERSION,
        "stationCatalog": STATION_CATALOG,
        "scenarioEncoding": SCENARIO_ENCODING,
        "evaluationMetrics": metrics,
        "perIntervalMetrics": per_interval,
        "syntheticDataDisclaimer": (
            "Trained strictly on synthetic passenger demand data for hackathon demonstration. "
            "Not validated for real-world transit operations."
        ),
    }
    joblib.dump(artifact, model_path)

    full_metrics = {
        "modelVersion": MODEL_VERSION,
        "samplesTotal": int(len(df)),
        "trainSamples": int(len(X_train)),
        "testSamples": int(len(X_test)),
        "evaluationMetrics": metrics,
        "perIntervalMetrics": per_interval,
        "disclaimer": artifact["syntheticDataDisclaimer"],
    }
    metrics_path.write_text(json.dumps(full_metrics, indent=2), encoding="utf-8")

    print("=== Metro Intelligence Passenger Demand Forecasting Training ===")
    print(f"Dataset saved : {dataset_path} ({len(df)} rows)")
    print(f"Model saved   : {model_path}")
    print(f"Metrics saved : {metrics_path}")
    print(f"Train / Test  : {len(X_train)} / {len(X_test)}")
    print(f"MAE           : {mae:.3f} passengers")
    print(f"RMSE          : {rmse:.3f} passengers")
    print(f"R2 Score      : {r2:.4f}")
    print(f"Per-interval  : {json.dumps(per_interval)}")
    print("NOTE: Synthetic demonstration model — NOT validated for real-world ridership planning.")

    return full_metrics


if __name__ == "__main__":
    configured_path = os.getenv("DEMAND_MODEL_PATH")
    target_path = Path(configured_path) if configured_path else DEFAULT_MODEL_PATH
    train_and_evaluate(model_path=target_path)
