import { useCallback, useEffect, useRef, useState } from 'react';
import { metroApi } from '../services/metroApi';

/**
 * Central state hook for the Smart Metro Control Center.
 * Connected strictly to live Spring Boot backend APIs — never fabricates live data.
 */
export function useMetroControl() {
  const [network, setNetwork] = useState(null);
  const [networkError, setNetworkError] = useState(null);
  const [networkLoading, setNetworkLoading] = useState(true);

  const [runId, setRunId] = useState(null);
  const [simState, setSimState] = useState(null);
  const [simError, setSimError] = useState(null);
  const [simLoading, setSimLoading] = useState(false);
  const [autoPlay, setAutoPlay] = useState(false);

  const [alerts, setAlerts] = useState([]);
  const [alertsError, setAlertsError] = useState(null);

  const [timeseries, setTimeseries] = useState([]);
  const [timeseriesError, setTimeseriesError] = useState(null);

  const [maintenanceResult, setMaintenanceResult] = useState(null);
  const [maintenanceError, setMaintenanceError] = useState(null);
  const [maintenanceLoading, setMaintenanceLoading] = useState(false);
  const [lastTelemetryItems, setLastTelemetryItems] = useState([]);

  const [optPreview, setOptPreview] = useState(null);
  const [optComparison, setOptComparison] = useState(null);
  const [optError, setOptError] = useState(null);
  const [optLoading, setOptLoading] = useState(false);
  const [optMessage, setOptMessage] = useState(null);

  const [demandForecast, setDemandForecast] = useState(null);
  const [demandError, setDemandError] = useState(null);
  const [demandLoading, setDemandLoading] = useState(false);

  const [backendReachable, setBackendReachable] = useState(null);
  const pollRef = useRef(null);
  const appliedOptIdRef = useRef(null);

  const loadOptimizationComparison = useCallback(async (optimizationId) => {
    if (!optimizationId) return;
    const { data, error } = await metroApi.getOptimizationComparison(optimizationId);
    if (!error) {
      setOptComparison(data);
    } else {
      setOptError(error);
    }
  }, []);

  const refreshRunData = useCallback(
    async (activeRunId) => {
      if (!activeRunId) return;
      const [stateRes, alertsRes, tsRes] = await Promise.all([
        metroApi.getSimulationState(activeRunId),
        metroApi.getAlerts(activeRunId),
        metroApi.getTimeseries(activeRunId, 60),
      ]);

      if (stateRes.error) {
        setSimError(stateRes.error);
        setBackendReachable(!stateRes.error.isOffline);
      } else {
        setSimState(stateRes.data);
        setSimError(null);
        setBackendReachable(true);
      }

      if (alertsRes.error) {
        setAlertsError(alertsRes.error);
      } else {
        setAlerts(alertsRes.data?.alerts || []);
        setAlertsError(null);
      }

      if (tsRes.error) {
        setTimeseriesError(tsRes.error);
      } else {
        setTimeseries(tsRes.data?.points || []);
        setTimeseriesError(null);
      }

      if (appliedOptIdRef.current) {
        const cmpRes = await metroApi.getOptimizationComparison(appliedOptIdRef.current);
        if (!cmpRes.error) {
          setOptComparison(cmpRes.data);
        }
      }
    },
    []
  );

  const loadDemandForecast = useCallback(
    async (stationCode = 'BL-03', targetRunId) => {
      const effectiveRunId = targetRunId ?? runId;
      if (!effectiveRunId) {
        setDemandError({
          endpoint: 'POST /api/analytics/demand-forecast',
          message: 'No active simulation run yet. Start or advance a run first.',
        });
        return;
      }
      setDemandLoading(true);
      setDemandError(null);
      const { data, error } = await metroApi.getDemandForecast({
        runId: effectiveRunId,
        stationCode,
        forecastIntervals: [15, 30, 60],
      });
      if (error) {
        setDemandError(error);
      } else {
        setDemandForecast(data);
        setDemandError(null);
      }
      setDemandLoading(false);
    },
    [runId]
  );

  const loadNetwork = useCallback(async () => {
    setNetworkLoading(true);
    const { data, error } = await metroApi.getNetwork();
    if (error) {
      setNetworkError(error);
      setBackendReachable(!error.isOffline);
      setNetworkLoading(false);
      return;
    }

    setNetwork(data);
    setNetworkError(null);
    setBackendReachable(true);
    setNetworkLoading(false);

    // Attach to existing runId=1 if already persisted in MySQL so live charts populate immediately.
    if (!runId) {
      const existing = await metroApi.getSimulationState(1);
      if (!existing.error && existing.data?.runId) {
        setRunId(existing.data.runId);
        await refreshRunData(existing.data.runId);
        const fc = await metroApi.getDemandForecast({
          runId: existing.data.runId,
          stationCode: 'BL-03',
          forecastIntervals: [15, 30, 60],
        });
        if (!fc.error) {
          setDemandForecast(fc.data);
          setDemandError(null);
        }
      }
    }
  }, [runId, refreshRunData]);

  useEffect(() => {
    loadNetwork();
  }, [loadNetwork]);

  const startSimulation = useCallback(
    async (scenario = 'NORMAL') => {
      setSimLoading(true);
      setSimError(null);
      let activeId = runId;

      if (!activeId) {
        const { data, error } = await metroApi.createSimulationRun({
          name: `Control Center Run (${scenario})`,
          scenario,
          simStartTime: '08:00',
        });
        if (error) {
          setSimError(error);
          setBackendReachable(!error.isOffline);
          setSimLoading(false);
          return;
        }
        activeId = data.runId;
        setRunId(activeId);
        appliedOptIdRef.current = null;
        setOptPreview(null);
        setOptComparison(null);
      } else if (simState?.status === 'PAUSED') {
        const resumeRes = await metroApi.resumeSimulation(activeId);
        if (resumeRes.error) {
          setSimError(resumeRes.error);
          setSimLoading(false);
          return;
        }
      }

      setAutoPlay(true);
      await refreshRunData(activeId);
      setSimLoading(false);
    },
    [runId, simState?.status, refreshRunData]
  );

  const pauseSimulation = useCallback(async () => {
    setAutoPlay(false);
    if (runId) {
      const { error } = await metroApi.pauseSimulation(runId);
      if (error) {
        setSimError(error);
      } else {
        await refreshRunData(runId);
      }
    }
  }, [runId, refreshRunData]);

  const advanceTick = useCallback(
    async (steps = 1) => {
      setSimLoading(true);
      setSimError(null);

      let activeId = runId;
      if (!activeId) {
        const { data, error } = await metroApi.createSimulationRun({
          name: 'Control Center Run',
          scenario: 'NORMAL',
          simStartTime: '08:00',
        });
        if (error) {
          setSimError(error);
          setBackendReachable(!error.isOffline);
          setSimLoading(false);
          return;
        }
        activeId = data.runId;
        setRunId(activeId);
      } else if (simState?.status === 'PAUSED') {
        const resumeRes = await metroApi.resumeSimulation(activeId);
        if (resumeRes.error) {
          setSimError(resumeRes.error);
          setSimLoading(false);
          return;
        }
      }

      const { error } = await metroApi.tickSimulation(activeId, steps);
      if (error) {
        setSimError(error);
        setAutoPlay(false);
        setBackendReachable(!error.isOffline);
      } else {
        setSimError(null);
        await refreshRunData(activeId);
      }
      setSimLoading(false);
    },
    [runId, simState?.status, refreshRunData]
  );

  const changeScenario = useCallback(
    async (scenario) => {
      setSimLoading(true);
      setSimError(null);
      if (!runId) {
        const { data, error } = await metroApi.createSimulationRun({
          name: `Control Center Run (${scenario})`,
          scenario,
          simStartTime: '08:00',
        });
        if (error) {
          setSimError(error);
          setBackendReachable(!error.isOffline);
          setSimLoading(false);
          return;
        }
        setRunId(data.runId);
        appliedOptIdRef.current = null;
        setOptPreview(null);
        setOptComparison(null);
        await refreshRunData(data.runId);
        setSimLoading(false);
        return;
      }

      const { error } = await metroApi.switchScenario(runId, scenario);
      if (error) {
        setSimError(error);
        setBackendReachable(!error.isOffline);
      } else {
        await refreshRunData(runId);
      }
      setSimLoading(false);
    },
    [runId, refreshRunData]
  );

  const triggerBreakdown = useCallback(
    async (payload) => {
      if (!runId) {
        setSimError({
          endpoint: 'POST /api/disruptions',
          message: 'Create or start a simulation run before injecting a disruption.',
        });
        return;
      }
      setSimLoading(true);
      setSimError(null);
      const { error } = await metroApi.createDisruption({
        runId,
        ...payload,
      });
      if (error) {
        setSimError(error);
        setBackendReachable(!error.isOffline);
      } else {
        await refreshRunData(runId);
      }
      setSimLoading(false);
    },
    [runId, refreshRunData]
  );

  const resolveDisruption = useCallback(
    async (id) => {
      setSimLoading(true);
      const { error } = await metroApi.resolveDisruption(id);
      if (error) {
        setSimError(error);
      } else if (runId) {
        await refreshRunData(runId);
      }
      setSimLoading(false);
    },
    [runId, refreshRunData]
  );

  const runFailureBatch = useCallback(
    async (items, tick = 0) => {
      setMaintenanceLoading(true);
      setMaintenanceError(null);
      const { data, error } = await metroApi.evaluateFailureBatch({
        runId: runId ?? 1,
        tick: simState?.currentTick ?? tick,
        items,
      });
      if (error) {
        setMaintenanceError(error);
        setBackendReachable(!error.isOffline);
      } else {
        setMaintenanceResult(data);
        setLastTelemetryItems(items);
        setBackendReachable(true);
      }
      setMaintenanceLoading(false);
    },
    [runId, simState?.currentTick]
  );

  const requestOptimizationPreview = useCallback(
    async (lineCode = 'BLUE', targetLoadFactor = 0.8) => {
      if (!runId) {
        setOptError({
          endpoint: 'POST /api/optimization/preview',
          message: 'Start or load a simulation run before running optimization preview.',
        });
        return;
      }
      setOptLoading(true);
      setOptError(null);
      setOptMessage(null);
      const { data, error } = await metroApi.previewOptimization({
        runId,
        lineCode,
        horizonTicks: 30,
        targetLoadFactor,
      });
      if (error) {
        setOptError(error);
        setBackendReachable(!error.isOffline);
      } else {
        setOptPreview(data);
        setBackendReachable(true);
      }
      setOptLoading(false);
    },
    [runId]
  );

  const applyOptimizationPlan = useCallback(async () => {
    if (!optPreview?.optimizationId) return;
    setOptLoading(true);
    setOptError(null);
    const { data, error } = await metroApi.applyOptimization({
      runId: optPreview.runId ?? runId,
      optimizationId: optPreview.optimizationId,
      stateVersion: optPreview.stateVersion,
    });
    if (error) {
      setOptError(error);
      setBackendReachable(!error.isOffline);
    } else {
      appliedOptIdRef.current = optPreview.optimizationId;
      setOptMessage(data.message || 'Optimization applied');
      setOptPreview((prev) => (prev ? { ...prev, status: 'APPLIED' } : prev));
      await Promise.all([
        refreshRunData(optPreview.runId ?? runId),
        loadOptimizationComparison(optPreview.optimizationId),
      ]);
    }
    setOptLoading(false);
  }, [optPreview, runId, refreshRunData, loadOptimizationComparison]);

  useEffect(() => {
    if (!autoPlay || !runId) {
      if (pollRef.current) clearInterval(pollRef.current);
      return undefined;
    }

    pollRef.current = setInterval(async () => {
      const { error } = await metroApi.tickSimulation(runId, 1);
      if (error) {
        setSimError(error);
        setAutoPlay(false);
        return;
      }
      await refreshRunData(runId);
    }, 3000);

    return () => {
      if (pollRef.current) clearInterval(pollRef.current);
    };
  }, [autoPlay, runId, refreshRunData]);

  return {
    network,
    networkError,
    networkLoading,
    loadNetwork,
    runId,
    simState,
    simError,
    simLoading,
    autoPlay,
    startSimulation,
    pauseSimulation,
    advanceTick,
    changeScenario,
    triggerBreakdown,
    resolveDisruption,
    alerts,
    alertsError,
    timeseries,
    timeseriesError,
    maintenanceResult,
    maintenanceError,
    maintenanceLoading,
    lastTelemetryItems,
    runFailureBatch,
    optPreview,
    optComparison,
    optError,
    optLoading,
    optMessage,
    requestOptimizationPreview,
    applyOptimizationPlan,
    loadOptimizationComparison,
    demandForecast,
    demandError,
    demandLoading,
    loadDemandForecast,
    backendReachable,
    apiBaseUrl: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  };
}
