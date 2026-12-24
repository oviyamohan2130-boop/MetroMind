import { AlertTriangle, CheckCircle2, ShieldAlert, TrainFront } from 'lucide-react';
import { formatNumber, formatPercent, getRiskBadgeClasses } from '../../utils/formatters';

function getLoadBarColor(pct) {
  if (pct >= 85) return 'bg-red-500';
  if (pct >= 70) return 'bg-amber-400';
  return 'bg-teal-400';
}

function getStatusBadge(status) {
  switch (status) {
    case 'DISABLED':
      return 'bg-red-500/15 text-red-300 border-red-500/40';
    case 'DELAYED':
      return 'bg-amber-500/15 text-amber-300 border-amber-500/40';
    case 'BOARDING':
      return 'bg-cyan-500/15 text-cyan-300 border-cyan-500/40';
    case 'STANDBY':
      return 'bg-slate-700/40 text-slate-300 border-slate-600/40';
    default:
      return 'bg-teal-500/15 text-teal-300 border-teal-500/40';
  }
}

/**
 * Reusable Live Train Overview table backed strictly by GET /api/network,
 * GET /api/simulation/runs/{runId}/state, and optional latest failure-batch results.
 * Never fabricates sensor values.
 */
export default function TrainOverviewTable({
  network,
  simState,
  maintenanceResult,
  title = 'Live Train Overview',
  compact = false,
}) {
  const stationsByCode = new Map(
    (network?.stations || []).map((s) => [s.stationCode, s.name])
  );
  const disruptions = simState?.activeDisruptions || [];
  const predictionsByTrain = new Map(
    (maintenanceResult?.predictions || []).map((p) => [p.trainCode, p])
  );

  const trains = simState?.trains || network?.trains || [];
  const rows = compact ? trains.slice(0, 6) : trains;

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h3 className="text-sm font-semibold text-slate-100 flex items-center gap-2">
            <TrainFront className="w-4 h-4 text-cyan-400" />
            {title} ({trains.length})
          </h3>
          <p className="text-xs text-slate-500">
            Operational status, occupancy, disruptions &amp; sensor health from actual backend responses
          </p>
        </div>
        {maintenanceResult && (
          <span className="px-2 py-0.5 rounded-full bg-cyan-500/10 border border-cyan-500/30 text-[10px] font-medium text-cyan-300">
            Risk source: {maintenanceResult.modelSource}
          </span>
        )}
      </div>

      {trains.length === 0 ? (
        <p className="text-xs text-slate-500 py-4 text-center">
          No fleet data loaded yet. Waiting for <span className="font-mono">GET /api/network</span>.
        </p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left">
            <thead>
              <tr className="border-b border-slate-800 text-slate-400">
                <th className="py-2 pr-3 font-medium">Train &amp; Line</th>
                <th className="py-2 pr-3 font-medium">Status</th>
                <th className="py-2 pr-3 font-medium">Location</th>
                <th className="py-2 pr-3 font-medium">Occupancy</th>
                <th className="py-2 pr-3 font-medium">Capacity %</th>
                <th className="py-2 pr-3 font-medium">Health / Risk</th>
                <th className="py-2 pr-3 font-medium">Disruptions</th>
                <th className="py-2 font-medium">Sensor Health</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/70">
              {rows.map((t) => {
                const status = t.status || t.defaultStatus || 'UNKNOWN';
                const loadPct = t.loadFactorPct != null ? Number(t.loadFactorPct) : null;
                const onboard = t.onboardPassengers != null ? t.onboardPassengers : null;
                const cap = t.capacity ?? 300;
                const currentName = t.currentStationCode
                  ? stationsByCode.get(t.currentStationCode) || t.currentStationCode
                  : 'Depot';
                const trainDisruptions = disruptions.filter(
                  (d) => d.trainCode === t.trainCode
                );
                const mlPred = predictionsByTrain.get(t.trainCode);
                const risk = mlPred?.riskLevel || t.riskLevel || null;
                const prob =
                  mlPred?.failureProbability != null
                    ? mlPred.failureProbability
                    : t.failureProbability != null
                      ? t.failureProbability
                      : null;
                const factorCount = mlPred?.topFactors?.length ?? 0;

                return (
                  <tr key={t.trainCode} className="hover:bg-navy-850/50 transition-colors">
                    <td className="py-2.5 pr-3 whitespace-nowrap">
                      <div className="flex items-center gap-2">
                        <span
                          className={`w-2 h-2 rounded-full ${
                            t.lineCode === 'BLUE' ? 'bg-blue-500' : 'bg-red-500'
                          }`}
                        />
                        <span className="font-mono font-semibold text-slate-100">
                          {t.trainCode}
                        </span>
                        <span className="text-[10px] text-slate-500">{t.lineCode}</span>
                      </div>
                    </td>
                    <td className="py-2.5 pr-3 whitespace-nowrap">
                      <span
                        className={`px-2 py-0.5 rounded-full border text-[10px] font-semibold ${getStatusBadge(
                          status
                        )}`}
                      >
                        {status}
                      </span>
                    </td>
                    <td className="py-2.5 pr-3">
                      <div className="text-slate-200 leading-tight">
                        {t.currentStationCode ? (
                          <>
                            <span className="font-medium">{currentName}</span>
                            {t.nextStationCode && (
                              <span className="text-slate-500"> &rarr; {t.nextStationCode}</span>
                            )}
                          </>
                        ) : (
                          <span className="text-slate-500">Depot (awaiting run)</span>
                        )}
                      </div>
                      {t.progressPct != null && t.nextStationCode && (
                        <div className="mt-1 w-28 h-1 rounded-full bg-navy-950 overflow-hidden">
                          <div
                            className="h-full bg-cyan-400"
                            style={{ width: `${Math.min(100, Math.max(0, t.progressPct))}%` }}
                          />
                        </div>
                      )}
                    </td>
                    <td className="py-2.5 pr-3 tabular-nums text-slate-300 whitespace-nowrap">
                      {onboard != null ? `${onboard} / ${cap}` : `— / ${cap}`}
                    </td>
                    <td className="py-2.5 pr-3 whitespace-nowrap">
                      {loadPct != null ? (
                        <div className="flex items-center gap-2">
                          <div className="w-16 h-1.5 rounded-full bg-navy-950 overflow-hidden">
                            <div
                              className={`h-full ${getLoadBarColor(loadPct)}`}
                              style={{ width: `${Math.min(100, Math.max(0, loadPct))}%` }}
                            />
                          </div>
                          <span className="tabular-nums text-slate-200">
                            {formatNumber(loadPct, 0)}%
                          </span>
                        </div>
                      ) : (
                        <span className="text-slate-500">—</span>
                      )}
                    </td>
                    <td className="py-2.5 pr-3 whitespace-nowrap">
                      <div className="flex items-center gap-1.5">
                        <span
                          className={`px-2 py-0.5 rounded-full border text-[10px] font-semibold ${getRiskBadgeClasses(
                            risk
                          )}`}
                        >
                          {risk || 'N/A'}
                        </span>
                        {prob != null && (
                          <span className="text-[11px] tabular-nums text-slate-400">
                            {formatPercent(prob * 100, 0)}
                          </span>
                        )}
                      </div>
                    </td>
                    <td className="py-2.5 pr-3 whitespace-nowrap">
                      {trainDisruptions.length > 0 ? (
                        <span className="inline-flex items-center gap-1 text-red-300 text-[11px] font-medium">
                          <AlertTriangle className="w-3.5 h-3.5" />
                          {trainDisruptions.length} active
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 text-slate-500 text-[11px]">
                          <CheckCircle2 className="w-3 h-3 text-teal-500/70" />
                          Clear
                        </span>
                      )}
                    </td>
                    <td className="py-2.5 whitespace-nowrap">
                      {mlPred ? (
                        factorCount > 0 ? (
                          <span
                            className="inline-flex items-center gap-1 text-amber-300 text-[11px]"
                            title={mlPred.topFactors.join(', ')}
                          >
                            <ShieldAlert className="w-3.5 h-3.5" />
                            {factorCount} factor{factorCount > 1 ? 's' : ''}
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1 text-teal-300 text-[11px]">
                            <CheckCircle2 className="w-3 h-3" />
                            Normal
                          </span>
                        )
                      ) : risk === 'HIGH' || risk === 'MEDIUM' ? (
                        <span className="text-[11px] text-amber-300">Check diagnostics</span>
                      ) : (
                        <span className="text-[11px] text-slate-500">Not evaluated</span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
