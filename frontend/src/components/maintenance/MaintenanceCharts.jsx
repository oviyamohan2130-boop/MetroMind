import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import ChartStateBox from '../dashboard/ChartStateBox';
import { formatNumber, formatPercent, getRiskBadgeClasses } from '../../utils/formatters';

const TOOLTIP_STYLE = {
  backgroundColor: '#0b1220',
  borderColor: '#1f304d',
  borderRadius: '8px',
  fontSize: '12px',
};

const DARK_CURSOR = { fill: 'rgba(34, 211, 238, 0.08)' };

// Documented normal-regime synthetic baselines directly from ai-service/scripts/train_model.py
export const SYNTHETIC_NORMAL_BASELINE = {
  motorTempC: 66.0,
  brakePressureBar: 7.2,
  vibrationMmS: 2.1,
  doorFaultCount: 0.4,
  mileageKm: 21500,
  hoursSinceMaintenance: 102.5,
};

function getRiskColor(riskLevel) {
  if (riskLevel === 'HIGH') return '#ef4444';
  if (riskLevel === 'MEDIUM') return '#f59e0b';
  return '#14b8a6';
}

export function RiskComparisonChart({
  predictions = [],
  sourceLabel = 'POST /api/maintenance/failure-batch',
}) {
  const data = [...predictions]
    .sort((a, b) => b.failureProbability - a.failureProbability)
    .map((p) => ({
      trainCode: p.trainCode,
      riskPct: Number((p.failureProbability * 100).toFixed(1)),
      riskLevel: p.riskLevel,
    }));

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Train-Wise Risk Comparison (%)</h3>
      <p className="text-xs text-slate-500 mb-3">
        Horizon: Next 60 simulated min &bull; Source: {sourceLabel}
      </p>

      {data.length === 0 ? (
        <ChartStateBox
          title="No risk predictions yet"
          subtitle="Click Run Prediction above to call Spring Boot POST /api/maintenance/failure-batch."
        />
      ) : (
        <div className="h-60 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data} layout="vertical" margin={{ top: 8, right: 20, left: 10, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis type="number" domain={[0, 100]} stroke="#64748b" fontSize={11} />
              <YAxis type="category" dataKey="trainCode" stroke="#cbd5e1" fontSize={11} width={45} />
              <Tooltip
                cursor={DARK_CURSOR}
                contentStyle={TOOLTIP_STYLE}
                formatter={(v) => [`${v}%`, 'Failure Risk']}
              />
              <ReferenceLine x={40} stroke="#f59e0b" strokeDasharray="4 4" />
              <ReferenceLine x={70} stroke="#ef4444" strokeDasharray="4 4" />
              <Bar dataKey="riskPct" name="Risk %" radius={[0, 4, 4, 0]}>
                {data.map((entry) => (
                  <Cell key={entry.trainCode} fill={getRiskColor(entry.riskLevel)} />
                ))}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}

export function SensorReadingsChart({
  telemetryItems = [],
  sourceLabel = 'Last Submitted Diagnostic Batch',
}) {
  const data = telemetryItems.map((t) => ({
    trainCode: t.trainCode,
    motorTempC: t.motorTempC,
    vibrationMmS: t.vibrationMmS,
    brakePressureBar: t.brakePressureBar,
  }));

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
      <h3 className="text-sm font-semibold text-slate-100">Sensor Readings Comparison</h3>
      <p className="text-xs text-slate-500 mb-3">
        Motor temp (&deg;C), vibration (mm/s) &amp; brake pressure (bar) &bull; {sourceLabel}
      </p>

      {data.length === 0 ? (
        <ChartStateBox
          title="No telemetry readings loaded"
          subtitle="Run Prediction above or enable Sample Preview mode to compare submitted sensor values."
        />
      ) : (
        <div className="h-60 w-full">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data} margin={{ top: 8, right: 12, left: -12, bottom: 0 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
              <XAxis dataKey="trainCode" stroke="#64748b" fontSize={11} />
              <YAxis stroke="#64748b" fontSize={11} />
              <Tooltip cursor={DARK_CURSOR} contentStyle={TOOLTIP_STYLE} />
              <Legend wrapperStyle={{ fontSize: '11px' }} />
              <ReferenceLine
                y={SYNTHETIC_NORMAL_BASELINE.motorTempC}
                stroke="#fb923c"
                strokeDasharray="4 4"
                label={{ value: '66°C norm', fill: '#fdba74', fontSize: 9, position: 'insideTopRight' }}
              />
              <Bar dataKey="motorTempC" name="Motor Temp (°C)" fill="#f97316" radius={[4, 4, 0, 0]} />
              <Bar dataKey="vibrationMmS" name="Vibration (mm/s)" fill="#22d3ee" radius={[4, 4, 0, 0]} />
              <Bar dataKey="brakePressureBar" name="Brake (bar)" fill="#14b8a6" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}

/**
 * Current submitted sensor values vs. documented synthetic normal baseline (train_model.py).
 */
export function SensorBaselineComparisonCard({ telemetryItems = [], predictions = [] }) {
  const predMap = new Map(predictions.map((p) => [p.trainCode, p]));

  if (telemetryItems.length === 0) {
    return (
      <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
        <h3 className="text-sm font-semibold text-slate-100">
          Train-Wise Health Overview &amp; Baseline Comparison
        </h3>
        <p className="text-xs text-slate-500 mt-0.5">
          All 6 diagnostic features vs. documented synthetic normal baseline (train_model.py)
        </p>
        <div className="mt-3">
          <ChartStateBox
            title="No diagnostic batch evaluated yet"
            subtitle="Submit a telemetry batch above to view all 6 sensor readings alongside baseline deltas."
            height="h-36"
          />
        </div>
      </div>
    );
  }

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
      <div>
        <h3 className="text-sm font-semibold text-slate-100">
          Train-Wise Health Overview &amp; Baseline Comparison ({telemetryItems.length})
        </h3>
        <p className="text-xs text-slate-500">
          Submitted readings vs. synthetic normal-regime means from{' '}
          <span className="font-mono">ai-service/scripts/train_model.py</span> (NOT historical real-world sensors)
        </p>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-xs text-left">
          <thead>
            <tr className="border-b border-slate-800 text-slate-400">
              <th className="py-2 pr-3 font-medium">Train</th>
              <th className="py-2 pr-3 font-medium">Motor Temp (vs 66&deg;C)</th>
              <th className="py-2 pr-3 font-medium">Brake (vs 7.2 bar)</th>
              <th className="py-2 pr-3 font-medium">Vibration (vs 2.1)</th>
              <th className="py-2 pr-3 font-medium">Doors (vs 0.4)</th>
              <th className="py-2 pr-3 font-medium">Mileage (km)</th>
              <th className="py-2 pr-3 font-medium">Maint. Hrs</th>
              <th className="py-2 pr-3 font-medium">Prob.</th>
              <th className="py-2 font-medium">Risk</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-800/70">
            {telemetryItems.map((t) => {
              const pred = predMap.get(t.trainCode);
              const highTemp = t.motorTempC > 80;
              const lowBrake = t.brakePressureBar < 6.0;
              const highVib = t.vibrationMmS > 4.0;
              const highDoor = t.doorFaultCount >= 2;
              const highMaint = t.hoursSinceMaintenance > 200;

              return (
                <tr key={t.trainCode}>
                  <td className="py-2.5 pr-3 font-mono font-semibold text-slate-100">{t.trainCode}</td>
                  <td className={`py-2.5 pr-3 tabular-nums ${highTemp ? 'text-red-300 font-semibold' : 'text-slate-300'}`}>
                    {formatNumber(t.motorTempC, 1)}&deg;C
                  </td>
                  <td className={`py-2.5 pr-3 tabular-nums ${lowBrake ? 'text-red-300 font-semibold' : 'text-slate-300'}`}>
                    {formatNumber(t.brakePressureBar, 1)} bar
                  </td>
                  <td className={`py-2.5 pr-3 tabular-nums ${highVib ? 'text-amber-300 font-semibold' : 'text-slate-300'}`}>
                    {formatNumber(t.vibrationMmS, 1)} mm/s
                  </td>
                  <td className={`py-2.5 pr-3 tabular-nums ${highDoor ? 'text-amber-300 font-semibold' : 'text-slate-300'}`}>
                    {t.doorFaultCount}
                  </td>
                  <td className="py-2.5 pr-3 tabular-nums text-slate-300">
                    {Number(t.mileageKm).toLocaleString()}
                  </td>
                  <td className={`py-2.5 pr-3 tabular-nums ${highMaint ? 'text-amber-300 font-semibold' : 'text-slate-300'}`}>
                    {formatNumber(t.hoursSinceMaintenance, 1)} h
                  </td>
                  <td className="py-2.5 pr-3 tabular-nums text-slate-200">
                    {pred ? formatPercent(pred.failureProbability * 100, 1) : '—'}
                  </td>
                  <td className="py-2.5">
                    <span
                      className={`px-2 py-0.5 rounded-full border text-[10px] font-semibold ${getRiskBadgeClasses(
                        pred?.riskLevel
                      )}`}
                    >
                      {pred?.riskLevel || 'N/A'}
                    </span>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </div>
  );
}
