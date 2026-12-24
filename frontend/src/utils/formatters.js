export function getCrowdingColor(crowdingPct) {
  if (crowdingPct == null || Number.isNaN(crowdingPct)) return '#475569';
  if (crowdingPct >= 80) return '#ef4444';
  if (crowdingPct >= 50) return '#f59e0b';
  return '#14b8a6';
}

export function getCrowdingLabel(crowdingPct) {
  if (crowdingPct == null || Number.isNaN(crowdingPct)) return 'No Data';
  if (crowdingPct >= 80) return 'Critical';
  if (crowdingPct >= 50) return 'Moderate';
  return 'Normal';
}

export function getRiskBadgeClasses(riskLevel) {
  switch (riskLevel) {
    case 'HIGH':
      return 'bg-red-500/15 text-red-300 border-red-500/40';
    case 'MEDIUM':
      return 'bg-amber-500/15 text-amber-300 border-amber-500/40';
    case 'LOW':
      return 'bg-teal-500/15 text-teal-300 border-teal-500/40';
    default:
      return 'bg-slate-700/40 text-slate-300 border-slate-600/40';
  }
}

export function getSeverityBadgeClasses(severity) {
  switch (severity) {
    case 'CRITICAL':
    case 'HIGH':
      return 'bg-red-500/15 text-red-300 border-red-500/40';
    case 'WARNING':
    case 'MEDIUM':
      return 'bg-amber-500/15 text-amber-300 border-amber-500/40';
    case 'INFO':
    case 'LOW':
      return 'bg-cyan-500/15 text-cyan-300 border-cyan-500/40';
    default:
      return 'bg-slate-700/40 text-slate-300 border-slate-600/40';
  }
}

export function getTrainStatusColor(status, riskLevel) {
  if (status === 'DISABLED') return '#ef4444';
  if (riskLevel === 'HIGH') return '#f97316';
  if (status === 'DELAYED') return '#f59e0b';
  if (status === 'STANDBY') return '#64748b';
  return '#22d3ee';
}

export function formatNumber(value, decimals = 1) {
  if (value == null || Number.isNaN(Number(value))) return '—';
  return Number(value).toFixed(decimals);
}

export function formatPercent(value, decimals = 1) {
  if (value == null || Number.isNaN(Number(value))) return '—';
  return `${Number(value).toFixed(decimals)}%`;
}

export function extractApiError(error, endpointLabel) {
  if (error?.response) {
    const status = error.response.status;
    const message =
      error.response.data?.message ||
      error.response.data?.detail ||
      error.response.statusText ||
      `HTTP ${status}`;
    const isNotImplemented = status === 404 || status === 405 || status === 501;
    return {
      endpoint: endpointLabel,
      status,
      isOffline: false,
      isNotImplemented,
      message: isNotImplemented
        ? `Endpoint not yet implemented on backend (HTTP ${status})`
        : message,
    };
  }

  return {
    endpoint: endpointLabel,
    status: null,
    isOffline: true,
    isNotImplemented: false,
    message: error?.message?.includes('Network Error')
      ? 'Spring Boot backend is unreachable at configured API URL (check port 8080 & CORS).'
      : error?.message || 'Network error while reaching backend API.',
  };
}
