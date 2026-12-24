import {
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import ChartStateBox from '../dashboard/ChartStateBox';

const TOOLTIP_STYLE = {
  backgroundColor: '#0b1220',
  borderColor: '#1f304d',
  borderRadius: '8px',
  fontSize: '12px',
};

export function OccupancyTrendChart({ points = [], error, sourceLabel = 'GET /api/analytics/timeseries' }) {
  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Train Occupancy Trend (%)</h3>
      <p className="text-xs text-slate-500 mb-3">Source: {sourceLabel}</p>

      {error || points.length === 0 ? (
        <ChartStateBox
          error={error}
          title="Train occupancy data pending"
          subtitle="Displays average & peak train load factor (%) once simulation ticks are recorded."
        />
      ) : (
        <div className="h-60 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={points} margin={{ top: 8, right: 12, left: -12, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="simClockTime" stroke="#64748b" fontSize={11} />
              <YAxis domain={[0, 110]} stroke="#64748b" fontSize={11} />
              <Tooltip contentStyle={TOOLTIP_STYLE} />
              <Legend wrapperStyle={{ fontSize: '11px' }} />
              <ReferenceLine y={80} stroke="#f59e0b" strokeDasharray="4 4" label={{ value: '80% Target', fill: '#fcd34d', fontSize: 10 }} />
              <Line type="monotone" dataKey="avgTrainLoadPct" name="Avg Load (%)" stroke="#14b8a6" strokeWidth={2} dot={{ r: 3 }} />
              <Line type="monotone" dataKey="maxTrainLoadPct" name="Max Load (%)" stroke="#f97316" strokeWidth={2} dot={{ r: 3 }} />
            </LineChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}

export function WaitingTimeTrendChart({ points = [], error, sourceLabel = 'GET /api/analytics/timeseries' }) {
  const optTicks = points.filter((p) => p.optimizationApplied).map((p) => p.simClockTime);

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Passenger Waiting Time Trend (min)</h3>
      <p className="text-xs text-slate-500 mb-3">Source: {sourceLabel}</p>

      {error || points.length === 0 ? (
        <ChartStateBox
          error={error}
          title="Waiting time trend pending"
          subtitle="Tracks average platform waiting time across simulation ticks."
        />
      ) : (
        <div className="h-60 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={points} margin={{ top: 8, right: 12, left: -12, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="simClockTime" stroke="#64748b" fontSize={11} />
              <YAxis stroke="#64748b" fontSize={11} />
              <Tooltip contentStyle={TOOLTIP_STYLE} />
              <Legend wrapperStyle={{ fontSize: '11px' }} />
              {optTicks.map((clock) => (
                <ReferenceLine
                  key={clock}
                  x={clock}
                  stroke="#a78bfa"
                  strokeDasharray="4 4"
                  label={{ value: 'OPT', fill: '#c4b5fd', fontSize: 10, position: 'top' }}
                />
              ))}
              <Line type="monotone" dataKey="avgWaitTimeMin" name="Avg Wait (min)" stroke="#22d3ee" strokeWidth={2.5} dot={{ r: 3 }} />
            </LineChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}
