import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import ChartStateBox from './ChartStateBox';
import { getCrowdingColor } from '../../utils/formatters';

const STATUS_COLORS = {
  ACTIVE: '#14b8a6',
  BOARDING: '#22d3ee',
  DELAYED: '#f59e0b',
  STANDBY: '#64748b',
  DISABLED: '#ef4444',
  MAINTENANCE: '#a855f7',
};

const TOOLTIP_STYLE = {
  backgroundColor: '#0b1220',
  borderColor: '#1f304d',
  borderRadius: '8px',
  fontSize: '12px',
};

export function PassengerFlowChart({ points = [], error, sourceLabel = 'GET /api/analytics/timeseries' }) {
  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Passenger Flow Over Time</h3>
      <p className="text-xs text-slate-500 mb-3">Source: {sourceLabel}</p>

      {error || points.length === 0 ? (
        <ChartStateBox
          error={error}
          title="Passenger flow series pending"
          subtitle="Start or advance a simulation run, or switch to Sample Preview mode."
        />
      ) : (
        <div className="h-60 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={points} margin={{ top: 8, right: 12, left: -6, bottom: 0 }}>
              <defs>
                <linearGradient id="paxGrad" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor="#22d3ee" stopOpacity={0.35} />
                  <stop offset="95%" stopColor="#22d3ee" stopOpacity={0.02} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="simClockTime" stroke="#64748b" fontSize={11} />
              <YAxis stroke="#64748b" fontSize={11} />
              <Tooltip contentStyle={TOOLTIP_STYLE} />
              <Area
                type="monotone"
                dataKey="totalWaitingPassengers"
                name="Waiting Passengers"
                stroke="#22d3ee"
                strokeWidth={2}
                fill="url(#paxGrad)"
              />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}

export function TrainStatusChart({ trains = [], error, sourceLabel = 'GET /api/simulation/runs/{runId}/state' }) {
  const counts = trains.reduce((acc, t) => {
    const key = t.status || t.defaultStatus || 'UNKNOWN';
    acc[key] = (acc[key] || 0) + 1;
    return acc;
  }, {});

  const data = Object.entries(counts).map(([name, value]) => ({ name, value }));

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Train Status Distribution</h3>
      <p className="text-xs text-slate-500 mb-3">Source: {sourceLabel}</p>

      {error || data.length === 0 ? (
        <ChartStateBox
          error={error}
          title="Train fleet status pending"
          subtitle="Connect GET /api/network or simulation state to display active vs. standby vs. delayed trains."
        />
      ) : (
        <div className="h-60 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <PieChart>
              <Pie
                data={data}
                dataKey="value"
                nameKey="name"
                cx="50%"
                cy="50%"
                innerRadius={52}
                outerRadius={82}
                paddingAngle={3}
              >
                {data.map((entry) => (
                  <Cell key={entry.name} fill={STATUS_COLORS[entry.name] || '#475569'} />
                ))}
              </Pie>
              <Tooltip contentStyle={TOOLTIP_STYLE} />
              <Legend wrapperStyle={{ fontSize: '11px' }} />
            </PieChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}

export function StationCrowdingChart({ queues = [], error, sourceLabel = 'GET /api/simulation/runs/{runId}/state' }) {
  const data = queues.map((q) => ({
    station: q.stationCode,
    name: q.stationName,
    crowdingPct: Number((q.crowdingPct ?? 0).toFixed(1)),
    waiting: q.waitingPassengers ?? 0,
  }));

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Station Crowding (%)</h3>
      <p className="text-xs text-slate-500 mb-3">Source: {sourceLabel}</p>

      {error || data.length === 0 ? (
        <ChartStateBox
          error={error}
          title="Station crowding pending"
          subtitle="Requires passengerQueues snapshot from backend simulation state."
        />
      ) : (
        <div className="h-60 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data} margin={{ top: 8, right: 12, left: -12, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="station" stroke="#64748b" fontSize={10} />
              <YAxis domain={[0, 100]} stroke="#64748b" fontSize={11} />
              <Tooltip
                cursor={{ fill: 'rgba(34, 211, 238, 0.08)' }}
                contentStyle={TOOLTIP_STYLE}
                formatter={(val, _key, item) => [
                  `${val}% (${item.payload.waiting} waiting)`,
                  item.payload.name,
                ]}
              />
              <Bar dataKey="crowdingPct" name="Crowding %" radius={[4, 4, 0, 0]}>
                {data.map((entry) => (
                  <Cell key={entry.station} fill={getCrowdingColor(entry.crowdingPct)} />
                ))}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}
