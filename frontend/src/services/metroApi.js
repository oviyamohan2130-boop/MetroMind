import { apiClient } from '../api/apiClient';
import { extractApiError } from '../utils/formatters';

/**
 * Centralized API service matching all implemented Spring Boot backend endpoints
 * and docs/API_CONTRACTS.md. Reuses src/api/apiClient.js.
 */
async function call(endpointLabel, fn) {
  try {
    const response = await fn();
    return { data: response.data, error: null };
  } catch (err) {
    return { data: null, error: extractApiError(err, endpointLabel) };
  }
}

export const metroApi = {
  getNetwork: () =>
    call('GET /api/network', () => apiClient.get('/network')),

  createSimulationRun: (payload) =>
    call('POST /api/simulation/runs', () => apiClient.post('/simulation/runs', payload)),

  tickSimulation: (runId, steps = 1) =>
    call(`POST /api/simulation/runs/${runId}/tick`, () =>
      apiClient.post(`/simulation/runs/${runId}/tick`, { steps })
    ),

  pauseSimulation: (runId) =>
    call(`POST /api/simulation/${runId}/pause`, () =>
      apiClient.post(`/simulation/${runId}/pause`, {})
    ),

  resumeSimulation: (runId) =>
    call(`POST /api/simulation/${runId}/resume`, () =>
      apiClient.post(`/simulation/${runId}/resume`, {})
    ),

  getSimulationState: (runId) =>
    call(`GET /api/simulation/runs/${runId}/state`, () =>
      apiClient.get(`/simulation/runs/${runId}/state`)
    ),

  switchScenario: (runId, scenario) =>
    call(`POST /api/simulation/runs/${runId}/scenario`, () =>
      apiClient.post(`/simulation/runs/${runId}/scenario`, { scenario })
    ),

  createDisruption: (payload) =>
    call('POST /api/disruptions', () => apiClient.post('/disruptions', payload)),

  resolveDisruption: (id) =>
    call(`POST /api/disruptions/${id}/resolve`, () =>
      apiClient.post(`/disruptions/${id}/resolve`, {})
    ),

  evaluateFailureBatch: (payload) =>
    call('POST /api/maintenance/failure-batch', () =>
      apiClient.post('/maintenance/failure-batch', payload)
    ),

  getAlerts: (runId, params = {}) =>
    call('GET /api/alerts', () =>
      apiClient.get('/alerts', { params: { runId, ...params } })
    ),

  previewOptimization: (payload) =>
    call('POST /api/optimization/preview', () =>
      apiClient.post('/optimization/preview', payload)
    ),

  applyOptimization: (payload) =>
    call('POST /api/optimization/apply', () =>
      apiClient.post('/optimization/apply', payload)
    ),

  getOptimizationComparison: (optimizationId, afterTick) =>
    call(`GET /api/optimization/${optimizationId}/comparison`, () =>
      apiClient.get(`/optimization/${optimizationId}/comparison`, {
        params: afterTick != null ? { afterTick } : undefined,
      })
    ),

  getTimeseries: (runId, lastTicks = 60) =>
    call('GET /api/analytics/timeseries', () =>
      apiClient.get('/analytics/timeseries', { params: { runId, lastTicks } })
    ),

  getDemandForecast: (payload) =>
    call('POST /api/analytics/demand-forecast', () =>
      apiClient.post('/analytics/demand-forecast', payload)
    ),
};
