import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { TrainFront } from 'lucide-react';
import ChartStateBox from '../dashboard/ChartStateBox';

const TOOLTIP_STYLE = {
  backgroundColor: '#0b1220',
  borderColor: '#1f304d',
  borderRadius: '8px',
  fontSize: '12px',
};

const DARK_CURSOR = { fill: 'rgba(34, 211, 238, 0.08)' };

export function HeadwayComparisonChart({ preview, sourceLabel = 'POST /api/optimization/preview' }) {
  const data = preview
    ? [
        {
          line: preview.lineCode,
          Before: preview.currentHeadwayMin,
          After: preview.recommendedHeadwayMin,
        },
      ]
    : [];

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Before / After Headway (min)</h3>
      <p className="text-xs text-slate-500 mb-3">Source: {sourceLabel}</p>

      {data.length === 0 ? (
        <ChartStateBox
          title="Headway comparison pending"
          subtitle="Run Optimization Preview to compare current vs. recommended train interval."
        />
      ) : (
        <div className="h-56 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data} margin={{ top: 8, right: 16, left: -12, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="line" stroke="#64748b" fontSize={12} />
              <YAxis domain={[0, 10]} stroke="#64748b" fontSize={11} />
              <Tooltip cursor={DARK_CURSOR} contentStyle={TOOLTIP_STYLE} />
              <Legend wrapperStyle={{ fontSize: '11px' }} />
              <Bar dataKey="Before" fill="#64748b" radius={[6, 6, 0, 0]} />
              <Bar dataKey="After" fill="#22d3ee" radius={[6, 6, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}

export function WaitTimeComparisonChart({ preview, sourceLabel = 'POST /api/optimization/preview' }) {
  const kpi = preview?.kpiComparison;
  const data = kpi
    ? [
        {
          label: 'Avg Wait Time (min)',
          Before: kpi.beforeAvgWaitMin,
          After: kpi.afterAvgWaitMin,
        },
      ]
    : [];

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Passenger Waiting Time Comparison</h3>
      <p className="text-xs text-slate-500 mb-3">Source: {sourceLabel}</p>

      {data.length === 0 ? (
        <ChartStateBox
          title="Waiting time comparison pending"
          subtitle="Appears once POST /api/optimization/preview returns kpiComparison."
        />
      ) : (
        <div className="h-56 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data} margin={{ top: 8, right: 16, left: -12, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="label" stroke="#64748b" fontSize={11} />
              <YAxis stroke="#64748b" fontSize={11} />
              <Tooltip cursor={DARK_CURSOR} contentStyle={TOOLTIP_STYLE} />
              <Legend wrapperStyle={{ fontSize: '11px' }} />
              <Bar dataKey="Before" fill="#f59e0b" radius={[6, 6, 0, 0]} />
              <Bar dataKey="After" fill="#14b8a6" radius={[6, 6, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}

export function CapacityUtilizationChart({ preview, sourceLabel = 'POST /api/optimization/preview' }) {
  const kpi = preview?.kpiComparison;
  const data = kpi
    ? [
        {
          label: 'Max Train Load (%)',
          Before: kpi.beforeMaxLoadPct,
          After: kpi.afterMaxLoadPct,
        },
      ]
    : [];

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Train Capacity Utilization (%)</h3>
      <p className="text-xs text-slate-500 mb-3">Source: {sourceLabel}</p>

      {data.length === 0 ? (
        <ChartStateBox
          title="Capacity utilization pending"
          subtitle="Shows peak occupancy vs. 80% target load factor once optimization preview runs."
        />
      ) : (
        <div className="h-56 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data} margin={{ top: 8, right: 16, left: -12, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="label" stroke="#64748b" fontSize={11} />
              <YAxis domain={[0, 110]} stroke="#64748b" fontSize={11} />
              <Tooltip cursor={DARK_CURSOR} contentStyle={TOOLTIP_STYLE} />
              <Legend wrapperStyle={{ fontSize: '11px' }} />
              <ReferenceLine y={80} stroke="#f59e0b" strokeDasharray="4 4" label={{ value: '80% Target', fill: '#fcd34d', fontSize: 10 }} />
              <Bar dataKey="Before" fill="#ef4444" radius={[6, 6, 0, 0]} />
              <Bar dataKey="After" fill="#14b8a6" radius={[6, 6, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}

export function StandbyRecommendationsCard({ preview, trains = [], sourceLabel = 'POST /api/optimization/preview' }) {
  const standbyTrains = trains.filter((t) => t.isStandby || t.status === 'STANDBY');

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
      <div>
        <h3 className="text-sm font-semibold text-slate-100">Standby Train Recommendations</h3>
        <p className="text-xs text-slate-500">Source: {sourceLabel}</p>
      </div>

      <div className="grid grid-cols-2 gap-3 text-xs">
        <div className="rounded-lg bg-navy-850 border border-slate-800 p-3">
          <p className="text-slate-400">Standby Trains Available</p>
          <p className="mt-1 text-xl font-semibold text-slate-100 tabular-nums">
            {standbyTrains.length > 0 ? standbyTrains.length : '—'}
          </p>
        </div>
        <div className="rounded-lg bg-navy-850 border border-slate-800 p-3">
          <p className="text-slate-400">Recommended Dispatch</p>
          <p className="mt-1 text-xl font-semibold text-cyan-300 tabular-nums">
            {preview ? `${preview.standbyTrainsToDeploy} train(s)` : '—'}
          </p>
        </div>
      </div>

      {standbyTrains.length === 0 ? (
        <p className="text-xs text-slate-500">
          Standby depot fleet loads once GET /api/network is available (or switch to Sample Preview).
        </p>
      ) : (
        <div className="space-y-2">
          {standbyTrains.map((t, idx) => {
            const recommended = preview && idx < preview.standbyTrainsToDeploy;
            return (
              <div
                key={t.trainCode}
                className={`flex items-center justify-between rounded-lg border px-3 py-2 text-xs ${
                  recommended
                    ? 'bg-teal-500/15 border-teal-500/40 text-teal-200'
                    : 'bg-navy-850 border-slate-800 text-slate-300'
                }`}
              >
                <span className="inline-flex items-center gap-2 font-mono font-semibold">
                  <TrainFront className="w-3.5 h-3.5" />
                  {t.trainCode} ({t.lineCode})
                </span>
                <span className="text-[11px]">
                  {recommended ? 'RECOMMEND TO DEPLOY' : 'IN DEPOT'}
                </span>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
