"""Pydantic contract schemas matching docs/ML_INTEGRATION.md and docs/JSON_DATA_CONTRACTS.md."""

from typing import List, Literal, Optional
from pydantic import BaseModel, Field


RiskLevel = Literal["LOW", "MEDIUM", "HIGH"]
ScenarioType = Literal["NORMAL", "PEAK_HOUR", "BREAKDOWN"]
ForecastInterval = Literal[15, 30, 60]


class TelemetryItem(BaseModel):
    trainCode: str
    motorTempC: float
    brakePressureBar: float
    vibrationMmS: float
    doorFaultCount: int = Field(ge=0)
    mileageKm: float = Field(ge=0.0)
    hoursSinceMaintenance: float = Field(ge=0.0)


class FailureBatchRequest(BaseModel):
    runId: int
    tick: int
    items: List[TelemetryItem]


class TrainPrediction(BaseModel):
    trainCode: str
    failureProbability: float = Field(ge=0.0, le=1.0)
    riskLevel: RiskLevel
    topFactors: List[str] = Field(default_factory=list)


class FailureBatchResponse(BaseModel):
    modelSource: Literal["FASTAPI_ML"] = "FASTAPI_ML"
    modelVersion: str
    predictions: List[TrainPrediction]


class DemandForecastRequest(BaseModel):
    runId: int = 0
    stationCode: str
    scenario: ScenarioType
    currentWaitingPassengers: int = Field(ge=0)
    recentArrivalRate: float = Field(ge=0.0)
    recentBoardingRate: float = Field(ge=0.0)
    recentDeniedBoardings: int = Field(ge=0)
    hourOfDay: int = Field(ge=0, le=23)
    dayOfWeek: int = Field(ge=0, le=6)
    previousDemand15m: Optional[float] = Field(default=None, ge=0.0)
    forecastIntervals: List[ForecastInterval] = Field(default_factory=lambda: [15, 30, 60], min_length=1)


class DemandIntervalPrediction(BaseModel):
    intervalMinutes: ForecastInterval
    predictedArrivals: float = Field(ge=0.0)
    predictedTotalDemand: float = Field(ge=0.0)


class DemandEvaluationMetrics(BaseModel):
    mae: float
    rmse: float
    r2Score: float


class DemandForecastResponse(BaseModel):
    stationCode: str
    scenario: ScenarioType
    modelSource: Literal["PYTHON_ML"] = "PYTHON_ML"
    modelVersion: str
    evaluationMetrics: Optional[DemandEvaluationMetrics] = None
    forecasts: List[DemandIntervalPrediction]
