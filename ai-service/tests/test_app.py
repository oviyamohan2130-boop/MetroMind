"""Unit and live HTTP contract tests for the Metro Intelligence AI service.

Uses Python standard library unittest + urllib + an ephemeral local Uvicorn server
so no extra packages beyond requirements.txt are required.
"""

from __future__ import annotations

import json
import os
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


class MetroAiServiceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.port = _find_free_port()
        cls.base_url = f"http://127.0.0.1:{cls.port}"
        config = uvicorn.Config(
            ai_app.app,
            host="127.0.0.1",
            port=cls.port,
            log_level="error",
        )
        cls.server = uvicorn.Server(config)
        cls.thread = threading.Thread(target=cls.server.run, daemon=True)
        cls.thread.start()

        # Wait for server to bind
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
        # Ensure real trained model is loaded at the start of each test
        ai_app.load_model_artifact(ai_app.DEFAULT_MODEL_PATH)

    def test_health_with_loaded_model(self) -> None:
        status, body = _http_json("GET", f"{self.base_url}/health")
        self.assertEqual(status, 200)
        self.assertEqual(body["status"], "ok")
        self.assertEqual(body["service"], "metro-ai-service")
        self.assertTrue(body["modelLoaded"])
        self.assertEqual(body["modelVersion"], "rf-v1-synthetic")

    def test_predict_failure_batch_success(self) -> None:
        payload = {
            "runId": 1,
            "tick": 15,
            "items": [
                {
                    "trainCode": "B-01",
                    "motorTempC": 64.5,
                    "brakePressureBar": 7.4,
                    "vibrationMmS": 1.8,
                    "doorFaultCount": 0,
                    "mileageKm": 15200.0,
                    "hoursSinceMaintenance": 60.0,
                },
                {
                    "trainCode": "B-02",
                    "motorTempC": 98.2,
                    "brakePressureBar": 4.9,
                    "vibrationMmS": 8.1,
                    "doorFaultCount": 4,
                    "mileageKm": 68400.0,
                    "hoursSinceMaintenance": 380.0,
                },
            ],
        }
        status, body = _http_json("POST", f"{self.base_url}/predict/failure-batch", payload)
        self.assertEqual(status, 200)
        self.assertEqual(body["modelSource"], "FASTAPI_ML")
        self.assertEqual(body["modelVersion"], "rf-v1-synthetic")
        self.assertEqual(len(body["predictions"]), 2)

        healthy, degraded = body["predictions"]
        self.assertEqual(healthy["trainCode"], "B-01")
        self.assertEqual(degraded["trainCode"], "B-02")
        self.assertGreaterEqual(healthy["failureProbability"], 0.0)
        self.assertLessEqual(degraded["failureProbability"], 1.0)
        self.assertGreater(degraded["failureProbability"], healthy["failureProbability"])
        self.assertEqual(healthy["riskLevel"], "LOW")
        self.assertEqual(degraded["riskLevel"], "HIGH")
        self.assertGreater(len(degraded["topFactors"]), 0)

    def test_predict_empty_items_handled_safely(self) -> None:
        payload = {"runId": 1, "tick": 0, "items": []}
        status, body = _http_json("POST", f"{self.base_url}/predict/failure-batch", payload)
        self.assertEqual(status, 200)
        self.assertEqual(body["modelSource"], "FASTAPI_ML")
        self.assertEqual(body["predictions"], [])

    def test_invalid_inputs_return_422(self) -> None:
        # Negative doorFaultCount & missing required fields
        invalid_payload = {
            "runId": 1,
            "tick": 5,
            "items": [
                {
                    "trainCode": "B-03",
                    "motorTempC": 75.0,
                    "brakePressureBar": 6.5,
                    "vibrationMmS": 2.5,
                    "doorFaultCount": -2,
                    "mileageKm": 12000.0,
                    "hoursSinceMaintenance": 100.0,
                }
            ],
        }
        status, body = _http_json("POST", f"{self.base_url}/predict/failure-batch", invalid_payload)
        self.assertEqual(status, 422)
        self.assertIn("detail", body)

        missing_field_payload = {
            "runId": 1,
            "tick": 5,
            "items": [{"trainCode": "B-04", "motorTempC": 70.0}],
        }
        status2, body2 = _http_json(
            "POST", f"{self.base_url}/predict/failure-batch", missing_field_payload
        )
        self.assertEqual(status2, 422)
        self.assertIn("detail", body2)

    def test_missing_model_returns_503_and_unloaded_health(self) -> None:
        missing_path = AI_SERVICE_DIR / "models" / "does_not_exist.joblib"
        loaded = ai_app.load_model_artifact(missing_path)
        self.assertFalse(loaded)

        h_status, h_body = _http_json("GET", f"{self.base_url}/health")
        self.assertEqual(h_status, 200)
        self.assertFalse(h_body["modelLoaded"])

        payload = {
            "runId": 1,
            "tick": 10,
            "items": [
                {
                    "trainCode": "B-01",
                    "motorTempC": 70.0,
                    "brakePressureBar": 7.0,
                    "vibrationMmS": 2.0,
                    "doorFaultCount": 0,
                    "mileageKm": 10000.0,
                    "hoursSinceMaintenance": 50.0,
                }
            ],
        }
        p_status, p_body = _http_json("POST", f"{self.base_url}/predict/failure-batch", payload)
        self.assertEqual(p_status, 503)
        self.assertIn("detail", p_body)

        # Restore model state for clean teardown
        ai_app.load_model_artifact(ai_app.DEFAULT_MODEL_PATH)


if __name__ == "__main__":
    unittest.main(verbosity=2)
