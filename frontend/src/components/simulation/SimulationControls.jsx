import { useState } from 'react';
import {
  AlertOctagon,
  FastForward,
  Pause,
  Play,
  SkipForward,
  Zap,
} from 'lucide-react';

const SCENARIOS = [
  { id: 'NORMAL', label: 'Normal', description: 'Baseline demand profile (1.0x)' },
  { id: 'PEAK_HOUR', label: 'Peak Hour', description: 'High commuter demand (2.2x–2.6x)' },
  { id: 'BREAKDOWN', label: 'Train Breakdown', description: 'Service disruption scenario' },
];

export default function SimulationControls({
  runId,
  network,
  simState,
  autoPlay,
  loading,
  onStart,
  onPause,
  onTick,
  onScenario,
  onTriggerBreakdown,
  onResolveDisruption,
}) {
  const [trainCode, setTrainCode] = useState('B-02');
  const [stationCode, setStationCode] = useState('BL-03');

  const trains = network?.trains || [];
  const stations = network?.stations || [];
  const activeScenario = simState?.scenario || null;
  const disruptions = simState?.activeDisruptions || [];

  return (
    <div className="space-y-4">
      <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-slate-100">Simulation Playback</h3>
            <p className="text-xs text-slate-500">
              {runId
                ? `Run #${runId} • Clock ${simState?.simClockTime ?? '—'} • Tick ${simState?.currentTick ?? 0}`
                : 'No simulation run created yet'}
            </p>
          </div>
          <div className="flex items-center gap-2 flex-wrap">
            {!autoPlay ? (
              <button
                type="button"
                disabled={loading}
                onClick={() => onStart(activeScenario || 'NORMAL')}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-teal-500 hover:bg-teal-400 disabled:opacity-50 text-navy-950 text-xs font-semibold transition-colors"
              >
                <Play className="w-3.5 h-3.5" />
                Start Simulation
              </button>
            ) : (
              <button
                type="button"
                onClick={onPause}
                className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-amber-500 hover:bg-amber-400 text-navy-950 text-xs font-semibold transition-colors"
              >
                <Pause className="w-3.5 h-3.5" />
                Pause
              </button>
            )}

            <button
              type="button"
              disabled={loading}
              onClick={() => onTick(1)}
              className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-navy-800 hover:bg-navy-700 border border-slate-700 disabled:opacity-50 text-slate-100 text-xs font-medium transition-colors"
            >
              <SkipForward className="w-3.5 h-3.5 text-cyan-400" />
              Advance +1 Tick
            </button>

            <button
              type="button"
              disabled={loading}
              onClick={() => onTick(5)}
              className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-navy-800 hover:bg-navy-700 border border-slate-700 disabled:opacity-50 text-slate-100 text-xs font-medium transition-colors"
            >
              <FastForward className="w-3.5 h-3.5 text-cyan-400" />
              +5 Ticks
            </button>
          </div>
        </div>

        <div>
          <p className="text-xs font-medium text-slate-400 mb-2">Scenario Profile</p>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
            {SCENARIOS.map((sc) => {
              const selected = activeScenario === sc.id;
              return (
                <button
                  key={sc.id}
                  type="button"
                  disabled={loading}
                  onClick={() => onScenario(sc.id)}
                  className={`text-left rounded-lg border p-3 transition-colors disabled:opacity-50 ${
                    selected
                      ? 'bg-cyan-500/15 border-cyan-400/50 text-cyan-200'
                      : 'bg-navy-850 border-slate-800 hover:border-slate-600 text-slate-300'
                  }`}
                >
                  <div className="flex items-center gap-2 text-xs font-semibold">
                    {sc.id === 'PEAK_HOUR' && <Zap className="w-3.5 h-3.5 text-amber-400" />}
                    {sc.id === 'BREAKDOWN' && <AlertOctagon className="w-3.5 h-3.5 text-red-400" />}
                    {sc.label}
                  </div>
                  <p className="mt-1 text-[11px] text-slate-400">{sc.description}</p>
                </button>
              );
            })}
          </div>
        </div>
      </div>

      <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
        <div>
          <h3 className="text-sm font-semibold text-slate-100">Disruption Injection</h3>
          <p className="text-xs text-slate-500">Calls POST /api/disruptions</p>
        </div>

        <div className="flex flex-wrap items-end gap-3">
          <label className="flex flex-col gap-1 text-xs text-slate-400">
            Train Code
            <select
              value={trainCode}
              onChange={(e) => setTrainCode(e.target.value)}
              className="px-3 py-1.5 rounded-lg bg-navy-950 border border-slate-700 text-slate-100 text-xs min-w-[140px] focus:outline-none focus:border-cyan-400"
            >
              {trains.length > 0 ? (
                trains.map((t) => (
                  <option key={t.trainCode} value={t.trainCode}>
                    {t.trainCode} ({t.lineCode}{t.isStandby ? ' • Standby' : ''})
                  </option>
                ))
              ) : (
                <option value="B-02">B-02</option>
              )}
            </select>
          </label>
          <label className="flex flex-col gap-1 text-xs text-slate-400">
            Station Code
            <select
              value={stationCode}
              onChange={(e) => setStationCode(e.target.value)}
              className="px-3 py-1.5 rounded-lg bg-navy-950 border border-slate-700 text-slate-100 text-xs min-w-[190px] focus:outline-none focus:border-cyan-400"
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
          </label>
          <button
            type="button"
            disabled={loading}
            onClick={() =>
              onTriggerBreakdown({
                disruptionType: 'TRAIN_BREAKDOWN',
                severity: 'HIGH',
                trainCode,
                stationCode,
                description: `Simulated breakdown on ${trainCode} at ${stationCode}`,
              })
            }
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-red-500/20 hover:bg-red-500/30 border border-red-500/40 text-red-200 text-xs font-semibold transition-colors disabled:opacity-50"
          >
            <AlertOctagon className="w-3.5 h-3.5" />
            Trigger Breakdown
          </button>
        </div>

        {disruptions.length > 0 && (
          <div className="pt-2 space-y-2 border-t border-slate-800">
            {disruptions.map((d) => (
              <div
                key={d.id}
                className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-red-500/10 border border-red-500/25 px-3 py-2 text-xs"
              >
                <span className="text-red-200">
                  {d.disruptionType} • {d.trainCode || d.stationCode} — {d.description}
                </span>
                <button
                  type="button"
                  onClick={() => onResolveDisruption(d.id)}
                  className="px-2.5 py-1 rounded bg-navy-900 hover:bg-navy-800 border border-slate-700 text-slate-200 text-[11px]"
                >
                  Resolve
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
