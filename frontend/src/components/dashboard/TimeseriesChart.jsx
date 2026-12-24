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
import { LineChart as LineChartIcon } from 'lucide-react';

export default function TimeseriesChart({ points = [], error }) {
  const optTicks = points.filter((p) => p.optimizationApplied).map((p) => p.simClockTime);

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <div className="flex items-center justify-between mb-3">
        <div>
          <h3 className="text-sm font-semibold text-slate-100">
            Waiting Time &amp; Train Load Trend
          </h3>
          <p className="text-xs text-slate-500">Source: GET /api/analytics/timeseries</p>
        </div>
      </div>

      {error ? (
        <div className="h-64 flex flex-col items-center justify-center rounded-lg border border-dashed border-slate-700/80 bg-navy-850/40 px-6 text-center gap-2">
          <LineChartIcon className="w-7 h-7 text-slate-600" />
          <p className="text-xs text-amber-300/90">{error.endpoint}: {error.message}</p>
          <p className="text-[11px] text-slate-500">
            Chart populates automatically once the backend timeseries endpoint returns data.
          </p>
        </div>
      ) : points.length === 0 ? (
        <div className="h-64 flex flex-col items-center justify-center rounded-lg border border-dashed border-slate-700/80 bg-navy-850/40 px-6 text-center gap-2">
          <LineChartIcon className="w-7 h-7 text-slate-600" />
          <p className="text-xs text-slate-400">No simulation timeseries points yet.</p>
          <p className="text-[11px] text-slate-500">
            Start or advance a simulation run to plot real metrics.
          </p>
        </div>
      ) : (
        <div className="h-64 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={points} margin={{ top: 10, right: 16, left: -8, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="simClockTime" stroke="#64748b" fontSize={11} />
              <YAxis yAxisId="wait" stroke="#22d3ee" fontSize={11} />
              <YAxis yAxisId="load" orientation="right" stroke="#14b8a6" fontSize={11} domain={[0, 110]} />
              <Tooltip
                contentStyle={{
                  backgroundColor: '#0b1220',
                  borderColor: '#1f304d',
                  borderRadius: '8px',
                  fontSize: '12px',
                }}
              />
              <Legend wrapperStyle={{ fontSize: '12px' }} />
              {optTicks.map((clock) => (
                <ReferenceLine
                  key={clock}
                  yAxisId="wait"
                  x={clock}
                  stroke="#a78bfa"
                  strokeDasharray="4 4"
                  label={{ value: 'OPT', fill: '#c4b5fd', fontSize: 10, position: 'top' }}
                />
              ))}
              <Line
                yAxisId="wait"
                type="monotone"
                dataKey="avgWaitTimeMin"
                name="Avg Wait (min)"
                stroke="#22d3ee"
                strokeWidth={2}
                dot={false}
              />
              <Line
                yAxisId="load"
                type="monotone"
                dataKey="avgTrainLoadPct"
                name="Avg Load (%)"
                stroke="#14b8a6"
                strokeWidth={2}
                dot={false}
              />
            </LineChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}
