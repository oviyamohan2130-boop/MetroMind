"""Unit and live HTTP contract tests for Passenger Demand Forecasting AI endpoint.

Covers: model loading, valid 15/30/60-min forecasts, non-negative predictions,
deterministic inference, invalid input rejection (422), missing-model 503 behavior,
and regression check on existing /health and /predict/failure-batch endpoints.
"""

from __future__ import annotations

import json
import socket
import sys
import threading
import time
import unittest
import urllib.error
import urllib.request
from pathlib import Path

import uvicorn

AI_SERVICE_DIR = Path(__file__).resolve().parent.parent
if str(AI_SERVICE_DIR) not in sys.path:
    sys.path.insert(0, str(AI_SERVICE_DIR))

import app as ai_app  # noqa: E402


def _find_free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        return int(s.getsockname()[1])


def _http_json(method: str, url: str, payload: dict | None = None) -> tuple[int, dict]:
    data = None
    headers = {}
    if payload is not None:
        data = json.dumps(payload).encode("utf-8")
        headers["Content-Type"] = "application/json"

    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=5) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as err:
        return err.code, json.loads(err.read().decode("utf-8"))


class DemandForecastServiceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.port = _find_free_port()
        cls.base_url = f"http://127.0.0.1:{cls.port}"
        config = uvicorn.Config(ai_app.app, host="127.0.0.1", port=cls.port, log_level="error")
        cls.server = uvicorn.Server(config)
        cls.thread = threading.Thread(target=cls.server.run, daemon=True)
        cls.thread.start()

        for _ in range(50):
            try:
                status, _ = _http_json("GET", f"{cls.base_url}/health")
                if status == 200:
                    return
            except Exception:
                time.sleep(0.1)
        raise RuntimeError("Test Uvicorn server did not start in time.")

    @classmethod
    def tearDownClass(cls) -> None:
        cls.server.should_exit = True
        cls.thread.join(timeout=5)

    def setUp(self) -> None:
        ai_app.load_model_artifact(ai_app.DEFAULT_MODEL_PATH)
        ai_app.load_demand_model_artifact(ai_app.DEFAULT_DEMAND_MODEL_PATH)

    def test_health_reports_both_models_loaded(self) -> None:
        status, body = _http_json("GET", f"{self.base_url}/health")
        self.assertEqual(status, 200)
        self.assertTrue(body["modelLoaded"])
        self.assertTrue(body["demandModelLoaded"])
        self.assertEqual(body["demandModelVersion"], "demand-rf-v1-synthetic")

    def test_valid_forecast_all_three_intervals_non_negative_and_monotonic(self) -> None:
        payload = {
            "runId": 1,
            "stationCode": "BL-03",
            "scenario": "PEAK_HOUR",
            "currentWaitingPassengers": 180,
            "recentArrivalRate": 55.0,
            "recentBoardingRate": 40.0,
            "recentDeniedBoardings": 12,
            "hourOfDay": 8,
            "dayOfWeek": 1,
            "forecastIntervals": [15, 30, 60],
        }
        status, body = _http_json("POST", f"{self.base_url}/predict/demand-forecast", payload)
        self.assertEqual(status, 200)
        self.assertEqual(body["stationCode"], "BL-03")
        self.assertEqual(body["modelSource"], "PYTHON_ML")
        self.assertEqual(body["modelVersion"], "demand-rf-v1-synthetic")
        self.assertIsNotNone(body["evaluationMetrics"])
        self.assertIn("mae", body["evaluationMetrics"])
        self.assertIn("rmse", body["evaluationMetrics"])
        self.assertIn("r2Score", body["evaluationMetrics"])

        forecasts = body["forecasts"]
        self.assertEqual([f["intervalMinutes"] for f in forecasts], [15, 30, 60])
        for f in forecasts:
            self.assertGreaterEqual(f["predictedArrivals"], 0.0)
            self.assertAlmostEqual(
                f["predictedTotalDemand"],
                180 + f["predictedArrivals"],
                places=2,
            )
        # Longer horizon forecasts should exceed shorter horizon during steady peak demand
        self.assertGreater(forecasts[1]["predictedArrivals"], forecasts[0]["predictedArrivals"])
        self.assertGreater(forecasts[2]["predictedArrivals"], forecasts[1]["predictedArrivals"])

    def test_deterministic_inference(self) -> None:
        payload = {
            "runId": 4,
            "stationCode": "RD-03",
            "scenario": "NORMAL",
            "currentWaitingPassengers": 45,
            "recentArrivalRate": 20.0,
            "recentBoardingRate": 19.5,
            "recentDeniedBoardings": 0,
            "hourOfDay": 14,
            "dayOfWeek": 3,
            "forecastIntervals": [15, 30, 60],
        }
        _, b1 = _http_json("POST", f"{self.base_url}/predict/demand-forecast", payload)
        _, b2 = _http_json("POST", f"{self.base_url}/predict/demand-forecast", payload)
        self.assertEqual(b1, b2)

    def test_invalid_inputs_rejected_with_422(self) -> None:
        bad_station = {
            "stationCode": "XX-99",
            "scenario": "NORMAL",
            "currentWaitingPassengers": 10,
            "recentArrivalRate": 12.0,
            "recentBoardingRate": 12.0,
            "recentDeniedBoardings": 0,
            "hourOfDay": 9,
            "dayOfWeek": 2,
        }
        s1, _ = _http_json("POST", f"{self.base_url}/predict/demand-forecast", bad_station)
        self.assertEqual(s1, 422)

        bad_interval = {
            "stationCode": "BL-03",
            "scenario": "NORMAL",
            "currentWaitingPassengers": -5,
            "recentArrivalRate": 12.0,
            "recentBoardingRate": 12.0,
            "recentDeniedBoardings": 0,
            "hourOfDay": 25,
            "dayOfWeek": 2,
            "forecastIntervals": [45],
        }
        s2, _ = _http_json("POST", f"{self.base_url}/predict/demand-forecast", bad_interval)
        self.assertEqual(s2, 422)

    def test_missing_demand_model_returns_503(self) -> None:
        loaded = ai_app.load_demand_model_artifact(AI_SERVICE_DIR / "models" / "missing_demand.joblib")
        self.assertFalse(loaded)
        payload = {
            "stationCode": "BL-03",
            "scenario": "NORMAL",
            "currentWaitingPassengers": 20,
            "recentArrivalRate": 15.0,
            "recentBoardingRate": 15.0,
            "recentDeniedBoardings": 0,
            "hourOfDay": 10,
            "dayOfWeek": 0,
        }
        status, body = _http_json("POST", f"{self.base_url}/predict/demand-forecast", payload)
        self.assertEqual(status, 503)
        self.assertIn("detail", body)

        ai_app.load_demand_model_artifact(ai_app.DEFAULT_DEMAND_MODEL_PATH)

    def test_existing_failure_endpoint_regression(self) -> None:
        payload = {
            "runId": 1,
            "tick": 10,
            "items": [
                {
                    "trainCode": "B-02",
                    "motorTempC": 98.2,
                    "brakePressureBar": 4.9,
                    "vibrationMmS": 8.1,
                    "doorFaultCount": 4,
                    "mileageKm": 68400.0,
                    "hoursSinceMaintenance": 380.0,
                }
            ],
        }
        status, body = _http_json("POST", f"{self.base_url}/predict/failure-batch", payload)
        self.assertEqual(status, 200)
        self.assertEqual(body["modelSource"], "FASTAPI_ML")
        self.assertEqual(body["predictions"][0]["riskLevel"], "HIGH")


if __name__ == "__main__":
    unittest.main(verbosity=2)
