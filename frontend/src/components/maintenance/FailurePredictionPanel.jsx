import { useState } from 'react';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { Clock, Cpu, Loader2, Play, Plus, Trash2, Wrench } from 'lucide-react';
import { formatPercent, getRiskBadgeClasses } from '../../utils/formatters';
import StatusBanner from '../dashboard/StatusBanner';

/**
 * Editable diagnostic batch inputs matching the 6 features of POST /api/maintenance/failure-batch.
 * Default values illustrate healthy vs. degraded profiles for testing; NOT live DB sensor history.
 */
const INITIAL_TELEMETRY_INPUTS = [
  {
    trainCode: 'B-01',
    motorTempC: 68.2,
    brakePressureBar: 7.3,
    vibrationMmS: 1.9,
    doorFaultCount: 0,
    mileageKm: 18420,
    hoursSinceMaintenance: 94.5,
  },
  {
    trainCode: 'B-02',
    motorTempC: 96.4,
    brakePressureBar: 5.1,
    vibrationMmS: 7.8,
    doorFaultCount: 4,
    mileageKm: 48250,
    hoursSinceMaintenance: 312,
  },
];

function getBarColor(riskLevel) {
  if (riskLevel === 'HIGH') return '#ef4444';
  if (riskLevel === 'MEDIUM') return '#f59e0b';
  return '#14b8a6';
}

/**
 * Deterministic operational maintenance recommendations derived strictly from
 * returned riskLevel and topFactors (rule-based guidance, not fabricated history).
 */
export function buildMaintenanceRecommendations(pred) {
  if (!pred) return [];
  const recs = [];
  const factors = (pred.topFactors || []).map((f) => f.toLowerCase());

  if (factors.some((f) => f.includes('motor') || f.includes('temp'))) {
    recs.push('Inspect traction motor cooling system and thermal sensors.');
  }
  if (factors.some((f) => f.includes('brake') || f.includes('pressure'))) {
    recs.push('Check pneumatic brake line pressure, seals, and compressor.');
  }
  if (factors.some((f) => f.includes('vibration'))) {
    recs.push('Inspect bogie bearings, suspension mounts, and wheel flats.');
  }
  if (factors.some((f) => f.includes('door'))) {
    recs.push('Run door actuator, obstruction sensor, and interlock diagnostics.');
  }
  if (factors.some((f) => f.includes('maintenance') || f.includes('hours') || f.includes('overdue'))) {
    recs.push('Schedule overdue preventive depot overhaul before next peak window.');
  }
  if (factors.some((f) => f.includes('mileage'))) {
    recs.push('Plan high-mileage wear inspection for bogie and traction assemblies.');
  }

  if (pred.riskLevel === 'HIGH' && recs.length === 0) {
    recs.push('Hold train from peak dispatch and perform immediate depot inspection.');
  } else if (pred.riskLevel === 'HIGH') {
    recs.unshift('Priority: prepare standby swap before next 60 simulated minutes.');
  } else if (pred.riskLevel === 'MEDIUM' && recs.length === 0) {
    recs.push('Increase telemetry monitoring frequency and queue off-peak inspection.');
  } else if (pred.riskLevel === 'LOW' && recs.length === 0) {
    recs.push('Continue normal service; no immediate maintenance action flagged.');
  }
  return recs;
}

export default function FailurePredictionPanel({
  network,
  result,
  error,
  loading,
  onEvaluate,
}) {
  const [items, setItems] = useState(INITIAL_TELEMETRY_INPUTS);
  const trainCodes = (network?.trains || []).map((t) => t.trainCode);

  const updateField = (idx, field, value) => {
    setItems((prev) =>
      prev.map((row, i) =>
        i === idx
          ? {
              ...row,
              [field]: field === 'trainCode' ? value : Number(value),
            }
          : row
      )
    );
  };

  const addTrain = () => {
    const used = new Set(items.map((i) => i.trainCode));
    const nextCode =
      trainCodes.find((c) => !used.has(c)) || `R-0${items.length + 1}`;
    setItems((prev) => [
      ...prev,
      {
        trainCode: nextCode,
        motorTempC: 76.0,
        brakePressureBar: 6.4,
        vibrationMmS: 3.8,
        doorFaultCount: 1,
        mileageKm: 28000,
        hoursSinceMaintenance: 190,
      },
    ]);
  };

  const removeTrain = (idx) => {
    setItems((prev) => prev.filter((_, i) => i !== idx));
  };

  const predictions = result?.predictions || [];
  const chartData = predictions.map((p) => ({
    trainCode: p.trainCode,
    probabilityPct: Number((p.failureProbability * 100).toFixed(1)),
    riskLevel: p.riskLevel,
  }));

  return (
    <div className="space-y-4">
      <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-4">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div className="space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <h3 className="text-sm font-semibold text-slate-100">
                Failure Risk Evaluation (Spring Boot &rarr; FastAPI / JAVA_FALLBACK)
              </h3>
              <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-cyan-500/15 border border-cyan-500/35 text-[10px] font-semibold text-cyan-300">
                <Clock className="w-3 h-3" />
                Horizon: Next 60 simulated min
              </span>
            </div>
            <p className="text-xs text-slate-500">
              Editable diagnostic telemetry batch (demo values — backend does not expose historical sensor CRUD). Calls{' '}
              <span className="font-mono text-cyan-400">POST /api/maintenance/failure-batch</span>.
            </p>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={addTrain}
              className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-navy-800 hover:bg-navy-700 border border-slate-700 text-xs font-medium text-slate-200"
            >
              <Plus className="w-3.5 h-3.5" />
              Add Train
            </button>
            <button
              type="button"
              disabled={loading || items.length === 0}
              onClick={() => onEvaluate(items)}
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-teal-500 hover:bg-teal-400 disabled:opacity-50 text-navy-950 text-xs font-semibold transition-colors"
            >
              {loading ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Play className="w-3.5 h-3.5" />}
              Run Prediction
            </button>
          </div>
        </div>

        <datalist id="metro-train-codes">
          {trainCodes.map((code) => (
            <option key={code} value={code} />
          ))}
        </datalist>

        <div className="overflow-x-auto">
          <table className="w-full text-xs text-left border-collapse">
            <thead>
              <tr className="border-b border-slate-800 text-slate-400">
                <th className="py-2 pr-3 font-medium">Train</th>
                <th className="py-2 pr-3 font-medium">Motor Temp (&deg;C)</th>
                <th className="py-2 pr-3 font-medium">Brake (bar)</th>
                <th className="py-2 pr-3 font-medium">Vibration (mm/s)</th>
                <th className="py-2 pr-3 font-medium">Door Faults</th>
                <th className="py-2 pr-3 font-medium">Mileage (km)</th>
                <th className="py-2 pr-3 font-medium">Maint. Hrs</th>
                <th className="py-2 w-10" />
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/70">
              {items.map((row, idx) => (
                <tr key={idx}>
                  <td className="py-2 pr-2">
                    <input
                      type="text"
                      list="metro-train-codes"
                      value={row.trainCode}
                      onChange={(e) => updateField(idx, 'trainCode', e.target.value)}
                      className="w-20 px-2 py-1 rounded bg-navy-950 border border-slate-700 text-slate-100 font-mono"
                    />
                  </td>
                  <td className="py-2 pr-2">
                    <input
                      type="number"
                      step="0.1"
                      value={row.motorTempC}
                      onChange={(e) => updateField(idx, 'motorTempC', e.target.value)}
                      className="w-20 px-2 py-1 rounded bg-navy-950 border border-slate-700 text-slate-100"
                    />
                  </td>
                  <td className="py-2 pr-2">
                    <input
                      type="number"
                      step="0.1"
                      value={row.brakePressureBar}
                      onChange={(e) => updateField(idx, 'brakePressureBar', e.target.value)}
                      className="w-20 px-2 py-1 rounded bg-navy-950 border border-slate-700 text-slate-100"
                    />
                  </td>
                  <td className="py-2 pr-2">
                    <input
                      type="number"
                      step="0.1"
                      value={row.vibrationMmS}
                      onChange={(e) => updateField(idx, 'vibrationMmS', e.target.value)}
                      className="w-20 px-2 py-1 rounded bg-navy-950 border border-slate-700 text-slate-100"
                    />
                  </td>
                  <td className="py-2 pr-2">
                    <input
                      type="number"
                      min="0"
                      value={row.doorFaultCount}
                      onChange={(e) => updateField(idx, 'doorFaultCount', e.target.value)}
                      className="w-16 px-2 py-1 rounded bg-navy-950 border border-slate-700 text-slate-100"
                    />
                  </td>
                  <td className="py-2 pr-2">
                    <input
                      type="number"
                      min="0"
                      value={row.mileageKm}
                      onChange={(e) => updateField(idx, 'mileageKm', e.target.value)}
                      className="w-24 px-2 py-1 rounded bg-navy-950 border border-slate-700 text-slate-100"
                    />
                  </td>
                  <td className="py-2 pr-2">
                    <input
                      type="number"
                      min="0"
                      step="0.5"
                      value={row.hoursSinceMaintenance}
                      onChange={(e) => updateField(idx, 'hoursSinceMaintenance', e.target.value)}
                      className="w-20 px-2 py-1 rounded bg-navy-950 border border-slate-700 text-slate-100"
                    />
                  </td>
                  <td className="py-2 text-right">
                    <button
                      type="button"
                      onClick={() => removeTrain(idx)}
                      className="p-1 text-slate-500 hover:text-red-400"
                      aria-label="Remove train row"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <p className="text-[11px] text-slate-500">
          Synthetic normal-regime baseline (<span className="font-mono">ai-service/scripts/train_model.py</span>):
          Motor Temp ~66.0&deg;C &bull; Brake Pressure ~7.2 bar &bull; Vibration ~2.1 mm/s &bull; Door Faults ~0.4 &bull;
          Mileage 5k–38k km &bull; Hours Since Maint 10–195 hrs.
        </p>

        {error && (
          <StatusBanner
            error={error}
            tone="error"
            onRetry={() => onEvaluate(items)}
          />
        )}
      </div>

      {result && (
        <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
          <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h3 className="text-sm font-semibold text-slate-100">
                  Prediction Results &amp; Recommendations
                </h3>
                <p className="text-[11px] text-slate-500">
                  Forecast horizon: next 60 simulated minutes (synthetic demo model)
                </p>
              </div>
              <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-cyan-500/15 border border-cyan-500/30 text-[11px] font-medium text-cyan-300">
                <Cpu className="w-3 h-3" />
                {result.modelSource} ({result.modelVersion})
              </span>
            </div>

            {result.modelSource === 'JAVA_FALLBACK' && (
              <p className="text-[11px] text-amber-300/90 bg-amber-500/10 border border-amber-500/25 rounded-lg px-3 py-2">
                Demo heuristic estimates returned via JAVA_FALLBACK because the ML model artifact is unavailable. Not real-world failure statistics.
              </p>
            )}

            <div className="space-y-2.5">
              {predictions.map((pred) => {
                const recs = buildMaintenanceRecommendations(pred);
                return (
                  <div
                    key={pred.trainCode}
                    className="rounded-lg bg-navy-850 border border-slate-800 p-3 space-y-2"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-sm font-semibold font-mono text-slate-100">
                        {pred.trainCode}
                      </span>
                      <div className="flex items-center gap-2">
                        <span className="text-sm font-semibold tabular-nums text-slate-200">
                          {formatPercent(pred.failureProbability * 100, 1)}
                        </span>
                        <span
                          className={`px-2 py-0.5 rounded-full border text-[10px] font-semibold ${getRiskBadgeClasses(
                            pred.riskLevel
                          )}`}
                        >
                          {pred.riskLevel}
                        </span>
                      </div>
                    </div>

                    {pred.topFactors?.length > 0 ? (
                      <div className="flex flex-wrap gap-1.5">
                        {pred.topFactors.map((factor) => (
                          <span
                            key={factor}
                            className="px-2 py-0.5 rounded bg-navy-950 border border-slate-700/80 text-[11px] text-slate-300"
                          >
                            {factor}
                          </span>
                        ))}
                      </div>
                    ) : (
                      <p className="text-[11px] text-slate-500">No elevated risk factors detected.</p>
                    )}

                    <div className="pt-1.5 border-t border-slate-800/80 space-y-1">
                      <p className="text-[10px] uppercase tracking-wider text-slate-500 inline-flex items-center gap-1">
                        <Wrench className="w-3 h-3 text-teal-400" />
                        Rule-Based Maintenance Guidance
                      </p>
                      <ul className="text-[11px] text-slate-300 list-disc pl-4 space-y-0.5">
                        {recs.map((rec) => (
                          <li key={rec}>{rec}</li>
                        ))}
                      </ul>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 flex flex-col">
            <h3 className="text-sm font-semibold text-slate-100 mb-1">
              Failure Probability by Train (%)
            </h3>
            <p className="text-xs text-slate-500 mb-3">
              Next 60 simulated minutes &bull; plotted strictly from latest API response
            </p>
            <div className="h-64 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData} margin={{ top: 8, right: 12, left: -12, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#1e293b" />
                  <XAxis dataKey="trainCode" stroke="#64748b" fontSize={12} />
                  <YAxis domain={[0, 100]} stroke="#64748b" fontSize={11} />
                  <Tooltip
                    cursor={{ fill: 'rgba(34, 211, 238, 0.08)' }}
                    formatter={(val) => [`${val}%`, 'Risk Score']}
                    contentStyle={{
                      backgroundColor: '#0b1220',
                      borderColor: '#1f304d',
                      borderRadius: '8px',
                      fontSize: '12px',
                    }}
                  />
                  <Bar dataKey="probabilityPct" radius={[6, 6, 0, 0]}>
                    {chartData.map((entry) => (
                      <Cell key={entry.trainCode} fill={getBarColor(entry.riskLevel)} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
