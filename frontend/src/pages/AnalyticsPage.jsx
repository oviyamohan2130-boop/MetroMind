import { useEffect, useState } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ComposedChart,
  Legend,
  Line,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { Cpu, Loader2, RefreshCw } from 'lucide-react';
import { PassengerFlowChart } from '../components/dashboard/OverviewCharts';
import {
  OccupancyTrendChart,
  WaitingTimeTrendChart,
} from '../components/simulation/SimulationCharts';
import ChartStateBox from '../components/dashboard/ChartStateBox';
import StatusBanner from '../components/dashboard/StatusBanner';
import { formatNumber } from '../utils/formatters';

const TOOLTIP_STYLE = {
  backgroundColor: '#0b1220',
  borderColor: '#1f304d',
  borderRadius: '8px',
  fontSize: '12px',
};

const DARK_CURSOR = { fill: 'rgba(34, 211, 238, 0.08)' };

export default function AnalyticsPage({ control, view, isPreview }) {
  const { simState, timeseries, timeseriesError, network } = view;
  const forecast = !isPreview ? control?.demandForecast : null;
  const forecastError = !isPreview ? control?.demandError : null;
  const forecastLoading = !isPreview ? control?.demandLoading : false;

  const [selectedStation, setSelectedStation] = useState(
    forecast?.stationCode || 'BL-03'
  );

  // Keep dropdown synchronized with the actually loaded forecast station on initial mount.
  useEffect(() => {
    if (forecast?.stationCode && !selectedStation) {
      setSelectedStation(forecast.stationCode);
    }
  }, [forecast?.stationCode, selectedStation]);

  const queues = simState?.passengerQueues || [];
  const stations = network?.stations || [];
  const sourceLabel = isPreview
    ? 'Sample Preview (Isolated Demo Dataset)'
    : 'GET /api/analytics/timeseries & state';

  const stationDist = queues.map((q) => ({
    station: q.stationCode,
    name: q.stationName,
    Waiting: q.waitingPassengers ?? 0,
    Capacity: q.platformCapacity ?? 250,
  }));

  const forecastChartData = (forecast?.forecasts || []).map((f) => ({
    horizon: `${f.intervalMinutes} min`,
    ObservedWaiting: forecast.currentWaitingPassengers ?? 0,
    Arrivals: f.predictedArrivals,
    TotalDemand: f.predictedTotalDemand,
  }));

  const hasBoardingFields = queues.some(
    (q) => q.arrivedThisTick != null || q.boardedThisTick != null
  );

  return (
    <div className="space-y-4">
      <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
        <PassengerFlowChart
          points={timeseries}
          error={timeseriesError}
          sourceLabel={sourceLabel}
        />
        <OccupancyTrendChart
          points={timeseries}
          error={timeseriesError}
          sourceLabel={sourceLabel}
        />
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
        <WaitingTimeTrendChart
          points={timeseries}
          error={timeseriesError}
          sourceLabel={sourceLabel}
        />

        {/* Denied Boardings & Crowding Over Time (real persisted timeseries fields) */}
        <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
          <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
            <div>
              <h3 className="text-sm font-semibold text-slate-100">
                Denied Boardings &amp; Crowding Trend
              </h3>
              <p className="text-xs text-slate-500">Source: {sourceLabel}</p>
            </div>
            <span className="px-2 py-0.5 rounded-full bg-teal-500/15 border border-teal-500/35 text-[10px] font-semibold text-teal-300">
              ACTUAL OBSERVED
            </span>
          </div>

          {timeseriesError || timeseries.length === 0 ? (
            <ChartStateBox
              error={timeseriesError}
              title="Denied boarding trend pending"
              subtitle="Tracks per-tick denied boardings and average platform crowding (%) from persisted simulation states."
            />
          ) : (
            <div className="h-60 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <ComposedChart data={timeseries} margin={{ top: 8, right: 12, left: -12, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                  <XAxis dataKey="simClockTime" stroke="#64748b" fontSize={11} />
                  <YAxis yAxisId="left" stroke="#64748b" fontSize={11} />
                  <YAxis yAxisId="right" orientation="right" domain={[0, 100]} stroke="#64748b" fontSize={11} />
                  <Tooltip cursor={DARK_CURSOR} contentStyle={TOOLTIP_STYLE} />
                  <Legend wrapperStyle={{ fontSize: '11px' }} />
                  <Bar
                    yAxisId="left"
                    dataKey="deniedBoardingsTick"
                    name="Denied (this tick)"
                    fill="#ef4444"
                    radius={[3, 3, 0, 0]}
                  />
                  <Line
                    yAxisId="right"
                    type="monotone"
                    dataKey="avgCrowdingPct"
                    name="Avg Crowding (%)"
                    stroke="#f59e0b"
                    strokeWidth={2}
                    dot={{ r: 2.5 }}
                  />
                </ComposedChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>

      {/* Passenger Demand Forecasting Section (Live API) */}
      <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h3 className="text-sm font-semibold text-slate-100">
                Station Passenger Demand Forecast (15 / 30 / 60 min)
              </h3>
              <span className="px-2 py-0.5 rounded-full bg-cyan-500/15 border border-cyan-500/35 text-[10px] font-semibold text-cyan-300">
                ML PREDICTED
              </span>
            </div>
            <p className="text-xs text-slate-500">
              Source: POST /api/analytics/demand-forecast (distinct from actual observed station queues)
            </p>
          </div>

          {!isPreview && (
            <div className="flex flex-wrap items-center gap-2">
              <select
                value={selectedStation}
                onChange={(e) => {
                  const code = e.target.value;
                  setSelectedStation(code);
                  control.loadDemandForecast(code);
                }}
                className="px-3 py-2 rounded-lg bg-navy-950 border border-slate-700 text-xs text-slate-100"
              >
                {stations.length > 0 ? (
                  stations.map((s) => (
                    <option key={s.stationCode} value={s.stationCode}>
                      {s.stationCode} — {s.name}
                    </option>
                  ))
                ) : (
                  <option value="BL-03">BL-03 — Central Interchange</option>
                )}
              </select>
              <button
                type="button"
                disabled={forecastLoading}
                onClick={() => control.loadDemandForecast(selectedStation)}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-cyan-500 hover:bg-cyan-400 disabled:opacity-50 text-navy-950 text-xs font-semibold transition-colors"
              >
                {forecastLoading ? (
                  <Loader2 className="w-3.5 h-3.5 animate-spin" />
                ) : (
                  <RefreshCw className="w-3.5 h-3.5" />
                )}
                Load Forecast
              </button>
            </div>
          )}
        </div>

        {isPreview ? (
          <ChartStateBox
            title="Demand forecasting runs in Live API mode"
            subtitle="Switch to Live API in the top bar to fetch live 15/30/60-min RandomForestRegressor predictions from Spring Boot + FastAPI."
            height="h-44"
          />
        ) : forecastError ? (
          <StatusBanner
            error={forecastError}
            onRetry={() => control.loadDemandForecast(selectedStation)}
          />
        ) : !forecast ? (
          <ChartStateBox
            title="No demand forecast loaded yet"
            subtitle="Select a station and click Load Forecast to call POST /api/analytics/demand-forecast."
            height="h-48"
          />
        ) : (
          <div className="space-y-3">
            <div className="flex flex-wrap items-center gap-2 text-xs">
              <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-cyan-500/15 border border-cyan-500/30 font-medium text-cyan-300">
                <Cpu className="w-3 h-3" />
                {forecast.modelSource} ({forecast.modelVersion})
              </span>
              <span className="px-2.5 py-1 rounded-full bg-navy-850 border border-slate-700 text-slate-300">
                {forecast.stationCode} • {forecast.stationName} • Tick {forecast.tick}
              </span>
              <span className="px-2.5 py-1 rounded-full bg-teal-500/10 border border-teal-500/30 text-teal-200">
                Actual Observed Waiting: {forecast.currentWaitingPassengers} • Rate: {formatNumber(forecast.observedRecentArrivalRate)} pax/min
              </span>
              {forecast.evaluationMetrics && (
                <span className="px-2.5 py-1 rounded-full bg-navy-850 border border-slate-700 text-slate-300">
                  MAE {formatNumber(forecast.evaluationMetrics.mae, 1)} • RMSE {formatNumber(forecast.evaluationMetrics.rmse, 1)} • R&sup2; {formatNumber(forecast.evaluationMetrics.r2Score, 3)}
                </span>
              )}
            </div>

            <div className="h-64 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={forecastChartData} margin={{ top: 8, right: 16, left: -6, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                  <XAxis dataKey="horizon" stroke="#64748b" fontSize={11} />
                  <YAxis stroke="#64748b" fontSize={11} />
                  <Tooltip cursor={DARK_CURSOR} contentStyle={TOOLTIP_STYLE} />
                  <Legend wrapperStyle={{ fontSize: '12px' }} />
                  <Bar dataKey="ObservedWaiting" name="Actual Observed Queue (Now)" fill="#64748b" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="Arrivals" name="Predicted Arrivals (ML)" fill="#22d3ee" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="TotalDemand" name="Total Forecast Demand (ML)" fill="#14b8a6" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        )}
      </div>

      <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
        <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
          <div>
            <h3 className="text-sm font-semibold text-slate-100">
              Station-Wise Passenger Distribution (Waiting vs. Platform Capacity)
            </h3>
            <p className="text-xs text-slate-500">Source: {sourceLabel}</p>
          </div>
          <span className="px-2 py-0.5 rounded-full bg-teal-500/15 border border-teal-500/35 text-[10px] font-semibold text-teal-300">
            ACTUAL OBSERVED
          </span>
        </div>

        {stationDist.length === 0 ? (
          <ChartStateBox
            title="Station distribution pending"
            subtitle="Requires passengerQueues snapshot from simulation state, or switch to Sample Preview mode."
            height="h-72"
          />
        ) : (
          <div className="h-72 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={stationDist} margin={{ top: 8, right: 16, left: -6, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                <XAxis dataKey="station" stroke="#64748b" fontSize={11} />
                <YAxis stroke="#64748b" fontSize={11} />
                <Tooltip
                  cursor={DARK_CURSOR}
                  contentStyle={TOOLTIP_STYLE}
                  labelFormatter={(code) => {
                    const match = stationDist.find((s) => s.station === code);
                    return match ? `${match.name} (${code})` : code;
                  }}
                />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Bar dataKey="Waiting" name="Waiting Passengers" fill="#22d3ee" radius={[4, 4, 0, 0]} />
                <Bar dataKey="Capacity" name="Platform Capacity" fill="#334155" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </div>

      {/* Station-Wise Boarding, Waiting & Denied Boarding Table */}
      {hasBoardingFields && (
        <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h3 className="text-sm font-semibold text-slate-100">
                Station Boarding &amp; Queue Throughput Snapshot
              </h3>
              <p className="text-xs text-slate-500">
                Observed passenger arrivals, boardings, denied boardings, and average wait per station
              </p>
            </div>
            <span className="px-2 py-0.5 rounded-full bg-teal-500/15 border border-teal-500/35 text-[10px] font-semibold text-teal-300">
              ACTUAL OBSERVED
            </span>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-xs text-left">
              <thead>
                <tr className="border-b border-slate-800 text-slate-400">
                  <th className="py-2 pr-3 font-medium">Station</th>
                  <th className="py-2 pr-3 font-medium">Line</th>
                  <th className="py-2 pr-3 font-medium">Waiting</th>
                  <th className="py-2 pr-3 font-medium">Arrived (Tick)</th>
                  <th className="py-2 pr-3 font-medium">Boarded (Tick)</th>
                  <th className="py-2 pr-3 font-medium">Denied</th>
                  <th className="py-2 pr-3 font-medium">Crowding</th>
                  <th className="py-2 font-medium">Avg Wait</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/70">
                {queues.map((q) => (
                  <tr key={q.stationCode}>
                    <td className="py-2 pr-3 text-slate-200">
                      <span className="font-mono text-[10px] text-slate-500 mr-1.5">{q.stationCode}</span>
                      {q.stationName}
                    </td>
                    <td className="py-2 pr-3 text-[10px] text-slate-400">{q.lineCode}</td>
                    <td className="py-2 pr-3 tabular-nums text-slate-200">{q.waitingPassengers}</td>
                    <td className="py-2 pr-3 tabular-nums text-cyan-300">{q.arrivedThisTick ?? '—'}</td>
                    <td className="py-2 pr-3 tabular-nums text-teal-300">{q.boardedThisTick ?? '—'}</td>
                    <td className={`py-2 pr-3 tabular-nums ${(q.deniedBoardings ?? 0) > 0 ? 'text-red-300 font-semibold' : 'text-slate-400'}`}>
                      {q.deniedBoardings ?? 0}
                    </td>
                    <td className="py-2 pr-3 tabular-nums text-slate-300">{formatNumber(q.crowdingPct, 1)}%</td>
                    <td className="py-2 tabular-nums text-slate-300">
                      {q.avgWaitMin != null ? `${formatNumber(q.avgWaitMin, 1)} min` : '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
