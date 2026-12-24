import { useState } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { AlertTriangle, CheckCircle2, Loader2, RefreshCw, Sigma, Sliders } from 'lucide-react';
import { formatNumber } from '../../utils/formatters';
import StatusBanner from '../dashboard/StatusBanner';

const DARK_CURSOR = { fill: 'rgba(34, 211, 238, 0.08)' };

export default function OptimizationPanel({
  simState,
  preview,
  comparison,
  error,
  loading,
  message,
  onPreview,
  onApply,
  onRefreshComparison,
}) {
  const [lineCode, setLineCode] = useState('BLUE');

  const kpiComparison = preview?.kpiComparison;
  const baselineKpis = preview?.baselineKpis;
  const projectedKpis = preview?.projectedOptimizedKpis;
  const formula = preview?.formulaBreakdown;
  const curPlan = preview?.currentOperatingPlan;
  const recPlan = preview?.recommendedOperatingPlan;

  const chartData =
    baselineKpis && projectedKpis
      ? [
          {
            metric: 'Avg Wait (min)',
            Before: baselineKpis.avgWaitMin,
            After: projectedKpis.avgWaitMin,
          },
          {
            metric: 'Avg Load (%)',
            Before: baselineKpis.avgLoadPct,
            After: projectedKpis.avgLoadPct,
          },
          {
            metric: 'Max Load (%)',
            Before: baselineKpis.maxLoadPct,
            After: projectedKpis.maxLoadPct,
          },
          {
            metric: 'Crowding Penalty',
            Before: baselineKpis.overcrowdingPenalty,
            After: projectedKpis.overcrowdingPenalty,
          },
          {
            metric: 'Denied Boarding',
            Before: baselineKpis.deniedBoardings,
            After: projectedKpis.deniedBoardings,
          },
        ]
      : kpiComparison
        ? [
            {
              metric: 'Avg Wait (min)',
              Before: kpiComparison.beforeAvgWaitMin,
              After: kpiComparison.afterAvgWaitMin,
            },
            {
              metric: 'Max Load (%)',
              Before: kpiComparison.beforeMaxLoadPct,
              After: kpiComparison.afterMaxLoadPct,
            },
            {
              metric: 'Denied Boarding',
              Before: kpiComparison.beforeDeniedBoardings,
              After: kpiComparison.afterDeniedBoardings,
            },
          ]
        : [];

  return (
    <div className="space-y-4">
      <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h3 className="text-sm font-semibold text-slate-100">
              Headway &amp; Standby Train Optimization
            </h3>
            <p className="text-xs text-slate-500">
              Calls POST /api/optimization/preview, /apply, and GET /api/optimization/&#123;id&#125;/comparison
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <select
              value={lineCode}
              onChange={(e) => setLineCode(e.target.value)}
              className="px-3 py-2 rounded-lg bg-navy-950 border border-slate-700 text-xs text-slate-100"
            >
              <option value="BLUE">Blue Line</option>
              <option value="RED">Red Line</option>
            </select>
            <button
              type="button"
              disabled={loading}
              onClick={() => onPreview(lineCode)}
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 disabled:opacity-50 text-navy-950 text-xs font-semibold transition-colors"
            >
              {loading ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Sliders className="w-3.5 h-3.5" />}
              Preview Optimization
            </button>
            {preview && preview.status !== 'APPLIED' && (
              <button
                type="button"
                disabled={loading}
                onClick={onApply}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-teal-500 hover:bg-teal-400 disabled:opacity-50 text-navy-950 text-xs font-semibold transition-colors"
              >
                <CheckCircle2 className="w-3.5 h-3.5" />
                Apply Plan
              </button>
            )}
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div className="rounded-lg bg-navy-850 border border-slate-800 p-3">
            <p className="text-[11px] uppercase tracking-wider text-slate-400">Blue Line Headway</p>
            <p className="mt-1 text-xl font-semibold text-slate-100 tabular-nums">
              {simState ? `${formatNumber(simState.blueHeadwayMin)} min` : '—'}
            </p>
          </div>
          <div className="rounded-lg bg-navy-850 border border-slate-800 p-3">
            <p className="text-[11px] uppercase tracking-wider text-slate-400">Red Line Headway</p>
            <p className="mt-1 text-xl font-semibold text-slate-100 tabular-nums">
              {simState ? `${formatNumber(simState.redHeadwayMin)} min` : '—'}
            </p>
          </div>
          <div className="rounded-lg bg-navy-850 border border-slate-800 p-3">
            <p className="text-[11px] uppercase tracking-wider text-slate-400">Avg Passenger Wait</p>
            <p className="mt-1 text-xl font-semibold text-slate-100 tabular-nums">
              {simState?.kpis ? `${formatNumber(simState.kpis.avgWaitTimeMin)} min` : '—'}
            </p>
          </div>
        </div>

        {error && (
          <StatusBanner
            error={error}
            onRetry={() => onPreview(lineCode)}
          />
        )}

        {message && (
          <div className="rounded-lg bg-teal-500/15 border border-teal-500/35 px-3 py-2 text-xs text-teal-200 flex items-center gap-2">
            <CheckCircle2 className="w-4 h-4 shrink-0" />
            {message}
          </div>
        )}
      </div>

      {!preview ? (
        <div className="rounded-xl bg-navy-900 border border-dashed border-slate-700/80 p-10 text-center space-y-2">
          <Sliders className="w-7 h-7 text-slate-600 mx-auto" />
          <p className="text-sm font-medium text-slate-300">No Optimization Preview Available</p>
          <p className="text-xs text-slate-500 max-w-md mx-auto">
            Click &ldquo;Preview Optimization&rdquo; to compute feasible headway recommendations, standby train dispatch counts, formula breakdown, and projected 30-minute lookahead KPIs from Spring Boot.
          </p>
        </div>
      ) : (
        <div className="space-y-4">
          <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
            <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-sm font-semibold text-slate-100">
                  Recommendation ({preview.lineCode})
                </h3>
                <div className="flex flex-wrap items-center gap-2">
                  {preview.capacityShortage && (
                    <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-amber-500/15 border border-amber-500/40 text-[10px] font-semibold text-amber-300">
                      <AlertTriangle className="w-3 h-3" />
                      CAPACITY SHORTAGE (+{preview.additionalTrainsNeeded} trains)
                    </span>
                  )}
                  <span className="px-2.5 py-0.5 rounded-full bg-cyan-500/15 border border-cyan-500/30 text-[11px] font-semibold text-cyan-300">
                    {preview.feasibilityStatus || preview.status}
                  </span>
                </div>
              </div>

              <p className="text-xs text-slate-300 leading-relaxed">{preview.actionSummary}</p>

              {preview.baselineFeasible === false && preview.baselineFeasibilityReason && (
                <p className="text-[11px] text-amber-300/90 bg-amber-500/10 border border-amber-500/25 rounded-lg px-3 py-2">
                  {preview.baselineFeasibilityReason}
                </p>
              )}

              {/* Current vs Recommended Operating Plan Side-by-Side */}
              {(curPlan || recPlan) && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 text-xs">
                  <div className="rounded-lg bg-navy-950/70 border border-slate-800 p-3 space-y-1">
                    <p className="text-[10px] uppercase tracking-wider text-slate-400">
                      Current Operating Plan
                    </p>
                    <p className="text-slate-200">
                      Headway: <span className="font-semibold tabular-nums">{formatNumber(curPlan?.headwayMin ?? preview.currentHeadwayMin)} min</span>
                    </p>
                    <p className="text-slate-400">
                      Active Healthy: <span className="text-slate-200 tabular-nums">{curPlan?.activeHealthyTrains ?? '—'}</span> • Standby: <span className="text-slate-200 tabular-nums">{curPlan?.standbyTrains ?? '—'}</span>
                    </p>
                  </div>
                  <div className="rounded-lg bg-teal-500/10 border border-teal-500/30 p-3 space-y-1">
                    <p className="text-[10px] uppercase tracking-wider text-teal-300">
                      Recommended Operating Plan
                    </p>
                    <p className="text-teal-100">
                      Headway: <span className="font-semibold tabular-nums">{formatNumber(recPlan?.headwayMin ?? preview.recommendedHeadwayMin)} min</span>
                    </p>
                    <p className="text-teal-200/80">
                      Active Healthy: <span className="text-teal-100 tabular-nums">{recPlan?.activeHealthyTrains ?? '—'}</span> • Standby: <span className="text-teal-100 tabular-nums">{recPlan?.standbyTrains ?? preview.standbyTrainsToDeploy}</span>
                    </p>
                  </div>
                </div>
              )}

              <div className="grid grid-cols-2 gap-2.5 text-xs">
                <div className="rounded-lg bg-navy-850 border border-slate-800 p-2.5">
                  <p className="text-slate-400">Headway Change</p>
                  <p className="font-semibold text-cyan-300 mt-0.5 tabular-nums">
                    {formatNumber(preview.currentHeadwayMin)} &rarr; {formatNumber(preview.recommendedHeadwayMin)} min
                  </p>
                </div>
                <div className="rounded-lg bg-navy-850 border border-slate-800 p-2.5">
                  <p className="text-slate-400">Standby Dispatch</p>
                  <p className="font-semibold text-teal-300 mt-0.5 tabular-nums">
                    {preview.standbyTrainsToDeploy} / {preview.availableStandbyTrains ?? preview.standbyTrainsToDeploy} available
                  </p>
                </div>
                <div className="rounded-lg bg-navy-850 border border-slate-800 p-2.5">
                  <p className="text-slate-400">Objective Score (J)</p>
                  <p className="font-semibold text-slate-100 mt-0.5 tabular-nums">
                    {formatNumber(preview.costScoreBefore, 2)} &rarr; {formatNumber(preview.costScoreAfter, 2)}
                  </p>
                </div>
                <div className="rounded-lg bg-navy-850 border border-slate-800 p-2.5">
                  <p className="text-slate-400">Candidates Evaluated</p>
                  <p className="font-semibold text-teal-300 mt-0.5 tabular-nums">
                    {preview.candidateCount ?? '—'}
                  </p>
                </div>
              </div>

              {preview.explanation && (
                <p className="text-[11px] text-slate-400 leading-relaxed bg-navy-950/60 border border-slate-800 rounded-lg p-2.5">
                  {preview.explanation}
                </p>
              )}

              {preview.status !== 'APPLIED' && (
                <button
                  type="button"
                  disabled={loading}
                  onClick={onApply}
                  className="w-full inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg bg-teal-500 hover:bg-teal-400 disabled:opacity-50 text-navy-950 text-xs font-semibold transition-colors"
                >
                  <CheckCircle2 className="w-4 h-4" />
                  Apply Recommendation
                </button>
              )}
            </div>

            <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-sm font-semibold text-slate-100">
                  Projected 30-Min Lookahead KPIs
                </h3>
                <span className="px-2 py-0.5 rounded-full bg-amber-500/15 border border-amber-500/35 text-[10px] font-semibold text-amber-300">
                  PROJECTED (MODEL)
                </span>
              </div>
              <p className="text-xs text-slate-500">
                Simulated preview estimate — distinct from actual post-apply measured KPIs below
              </p>
              <div className="h-64 w-full pt-1">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={chartData} margin={{ top: 8, right: 12, left: -12, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                    <XAxis dataKey="metric" stroke="#64748b" fontSize={10} />
                    <YAxis stroke="#64748b" fontSize={11} />
                    <Tooltip
                      cursor={DARK_CURSOR}
                      contentStyle={{
                        backgroundColor: '#0b1220',
                        borderColor: '#1f304d',
                        borderRadius: '8px',
                        fontSize: '12px',
                      }}
                    />
                    <Legend wrapperStyle={{ fontSize: '12px' }} />
                    <Bar dataKey="Before" name="Baseline (Projected)" fill="#64748b" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="After" name="Optimized (Projected)" fill="#14b8a6" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* Mathematical Objective & Constraint Formula Breakdown */}
          {formula && (
            <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-sm font-semibold text-slate-100 flex items-center gap-2">
                  <Sigma className="w-4 h-4 text-cyan-400" />
                  Objective Score &amp; Capacity Constraint Breakdown
                </h3>
                <span className="font-mono text-[11px] text-cyan-300 bg-navy-950 border border-slate-800 rounded-lg px-2.5 py-1">
                  J(k,h) = {formula.weightWait}&middot;wait + {formula.weightCrowd}&middot;crowd + {formula.weightDenied}&middot;(denied/10) + {formula.weightStandby}&middot;k
                </span>
              </div>

              <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-6 gap-2.5 text-xs">
                <div className="rounded-lg bg-navy-950 border border-slate-800 p-2.5">
                  <p className="text-[10px] text-slate-400">Peak Arrival (&lambda; max)</p>
                  <p className="mt-0.5 font-semibold text-slate-100 tabular-nums">
                    {formatNumber(formula.peakArrivalRatePerMin, 1)} / min
                  </p>
                </div>
                <div className="rounded-lg bg-navy-950 border border-slate-800 p-2.5">
                  <p className="text-[10px] text-slate-400">Train Capacity (C)</p>
                  <p className="mt-0.5 font-semibold text-slate-100 tabular-nums">
                    {formula.trainCapacity} pax
                  </p>
                </div>
                <div className="rounded-lg bg-navy-950 border border-slate-800 p-2.5">
                  <p className="text-[10px] text-slate-400">Target Load (&rho;)</p>
                  <p className="mt-0.5 font-semibold text-slate-100 tabular-nums">
                    {formatNumber(formula.targetLoadFactor * 100, 0)}%
                  </p>
                </div>
                <div className="rounded-lg bg-navy-950 border border-slate-800 p-2.5">
                  <p className="text-[10px] text-slate-400">Capacity Headway (h_cap)</p>
                  <p className="mt-0.5 font-semibold text-amber-300 tabular-nums">
                    {formatNumber(formula.capacityHeadwayMin, 2)} min
                  </p>
                </div>
                <div className="rounded-lg bg-navy-950 border border-slate-800 p-2.5">
                  <p className="text-[10px] text-slate-400">Fleet Headway (h_fleet)</p>
                  <p className="mt-0.5 font-semibold text-cyan-300 tabular-nums">
                    {formatNumber(formula.fleetMinHeadwayMin, 2)} min
                  </p>
                </div>
                <div className="rounded-lg bg-navy-950 border border-slate-800 p-2.5">
                  <p className="text-[10px] text-slate-400">Headway Bounds</p>
                  <p className="mt-0.5 font-semibold text-slate-200 tabular-nums">
                    {formatNumber(formula.minHeadwayMin, 1)}–{formatNumber(formula.maxHeadwayMin, 1)} min
                  </p>
                </div>
              </div>
              <p className="text-[11px] text-slate-500">
                Round-trip cycle: {formatNumber(formula.roundTripMin, 0)} min &bull; Healthy active trains: {formula.healthyActiveTrains} &bull; Standby pool: {formula.standbyAvailable} &bull; Lookahead horizon: {formula.horizonTicks} ticks &bull; Increment: {formatNumber(formula.headwayIncrementMin, 1)} min.
              </p>
            </div>
          )}
        </div>
      )}

      {comparison && (
        <div className="rounded-xl bg-navy-900 border border-teal-500/35 p-4 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <h3 className="text-sm font-semibold text-slate-100">
                  Actual Measured Before / After Comparison
                </h3>
                <span className="px-2 py-0.5 rounded-full bg-teal-500/15 border border-teal-500/40 text-[10px] font-semibold text-teal-300">
                  ACTUAL MEASURED
                </span>
              </div>
              <p className="text-xs text-slate-500">
                {comparison.comparisonStatus} • Tick {comparison.beforeTick}
                {comparison.afterTick != null ? ` → Tick ${comparison.afterTick} (${comparison.ticksElapsed} tick(s) elapsed)` : ''}
              </p>
            </div>
            <button
              type="button"
              onClick={() => onRefreshComparison?.(comparison.optimizationId)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-navy-800 hover:bg-navy-700 border border-slate-700 text-xs text-slate-200"
            >
              <RefreshCw className="w-3.5 h-3.5" />
              Refresh Comparison
            </button>
          </div>

          {comparison.metricDeltas?.length > 0 ? (
            <div className="overflow-x-auto">
              <table className="w-full text-xs text-left">
                <thead>
                  <tr className="border-b border-slate-800 text-slate-400">
                    <th className="py-2 pr-3">Metric</th>
                    <th className="py-2 pr-3">Before</th>
                    <th className="py-2 pr-3">After</th>
                    <th className="py-2 pr-3">Delta</th>
                    <th className="py-2 pr-3">Improvement %</th>
                    <th className="py-2">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {comparison.metricDeltas.map((m) => (
                    <tr key={m.metric}>
                      <td className="py-2 pr-3 font-mono text-slate-200">{m.metric}</td>
                      <td className="py-2 pr-3 tabular-nums text-slate-300">{m.beforeValue} {m.unit}</td>
                      <td className="py-2 pr-3 tabular-nums text-slate-300">{m.afterValue} {m.unit}</td>
                      <td className="py-2 pr-3 tabular-nums text-slate-300">{m.delta > 0 ? `+${m.delta}` : m.delta}</td>
                      <td className="py-2 pr-3 tabular-nums text-cyan-300">
                        {m.improvementPct != null ? `${m.improvementPct}%` : 'N/A'}
                      </td>
                      <td className="py-2 text-slate-400">{m.percentageStatus}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <p className="text-xs text-slate-400">{comparison.message}</p>
          )}
        </div>
      )}
    </div>
  );
}
