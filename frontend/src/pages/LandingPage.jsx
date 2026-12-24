import {
  Activity,
  ArrowRight,
  BarChart3,
  LayoutDashboard,
  Map as MapIcon,
  ShieldAlert,
  Sliders,
  TrainFront,
  Users,
} from 'lucide-react';
import { formatNumber, getRiskBadgeClasses } from '../utils/formatters';

const FEATURE_CARDS = [
  {
    id: 'map',
    title: 'Live Network & Train Tracking',
    description:
      'Interactive Blue & Red line schematic with real-time station crowding, transfer hub status, and train positions.',
    image: '/images/metro-platform-interior.svg',
    icon: MapIcon,
    cta: 'Open Live Map',
  },
  {
    id: 'analytics',
    title: 'Passenger Flow & Demand AI',
    description:
      'Monitor platform queues, waiting times, boarding throughput, and 15/30/60-min ML demand forecasts.',
    image: '/images/metro-passengers-flow.svg',
    icon: BarChart3,
    cta: 'View Analytics',
  },
  {
    id: 'optimization',
    title: 'Control Center Optimization',
    description:
      'Deterministic headway scheduling, standby fleet dispatch, feasibility checks, and actual KPI comparisons.',
    image: '/images/metro-control-center.svg',
    icon: Sliders,
    cta: 'Optimize Schedule',
  },
];

export default function LandingPage({ view, isPreview, onNavigate }) {
  const { network, simState, alerts, maintenanceResult } = view;

  const lines = network?.lines || [];
  const stations = network?.stations || [];
  const trains = simState?.trains || network?.trains || [];
  const activeCount = trains.filter(
    (t) => (t.status || t.defaultStatus) !== 'STANDBY' && (t.status || t.defaultStatus) !== 'DISABLED'
  ).length;
  const standbyCount = trains.filter((t) => t.isStandby || t.status === 'STANDBY').length;
  const waitingTotal = simState?.kpis?.totalWaitingPassengers ?? null;
  const disruptionsCount = simState?.kpis?.activeDisruptions ?? simState?.activeDisruptions?.length ?? 0;

  const riskByTrain = new Map(
    (maintenanceResult?.predictions || []).map((p) => [p.trainCode, p])
  );

  return (
    <div className="space-y-5">
      {/* Hero Banner with Local Architectural Metro Illustration */}
      <section className="relative rounded-2xl overflow-hidden border border-slate-800/90 bg-navy-900 shadow-xl">
        <img
          src="/images/metro-hero-station.svg"
          alt="Modern underground metro train arriving at an illuminated platform"
          className="w-full h-[300px] sm:h-[340px] object-cover object-center opacity-85"
        />
        <div className="absolute inset-0 bg-gradient-to-r from-navy-950/95 via-navy-950/80 to-navy-950/35" />
        <div className="absolute inset-0 bg-gradient-to-t from-navy-950 via-transparent to-transparent" />

        <div className="absolute inset-0 p-6 sm:p-8 lg:p-10 flex flex-col justify-between">
          <div className="flex flex-wrap items-center gap-2">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-teal-500/15 border border-teal-400/40 text-[11px] font-semibold text-teal-300 tracking-wide uppercase">
              <span className="w-1.5 h-1.5 rounded-full bg-teal-400" />
              {isPreview ? 'Sample Preview Mode' : network ? 'Network Connected' : 'Connecting to Backend'}
            </span>
            <span className="px-3 py-1 rounded-full bg-navy-950/70 border border-slate-700/80 text-[11px] text-slate-300">
              Simulated Demo Network • Blue &amp; Red Lines
            </span>
          </div>

          <div className="max-w-2xl space-y-3">
            <h2 className="text-2xl sm:text-3xl lg:text-4xl font-bold text-slate-50 tracking-tight leading-tight">
              MetroMind Operations{' '}
              <span className="text-transparent bg-clip-text bg-gradient-to-r from-cyan-400 to-teal-300">
                Control Center
              </span>
            </h2>
            <p className="text-xs sm:text-sm text-slate-300 leading-relaxed max-w-xl">
              Unified urban rail simulation, passenger flow monitoring, predictive failure
              detection, and deterministic headway optimization powered by Spring Boot, MySQL,
              and Python Scikit-learn ML.
            </p>

            <div className="flex flex-wrap items-center gap-2.5 pt-2">
              <button
                type="button"
                onClick={() => onNavigate('overview')}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-teal-500 hover:bg-teal-400 text-navy-950 text-xs sm:text-sm font-semibold transition-colors shadow-lg shadow-teal-500/20"
              >
                <LayoutDashboard className="w-4 h-4" />
                Enter Control Overview
                <ArrowRight className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={() => onNavigate('simulation')}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-navy-900/90 hover:bg-navy-800 border border-slate-700 text-slate-100 text-xs sm:text-sm font-medium transition-colors"
              >
                <Activity className="w-4 h-4 text-cyan-400" />
                Simulation Controls
              </button>
              <button
                type="button"
                onClick={() => onNavigate('maintenance')}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-navy-900/90 hover:bg-navy-800 border border-slate-700 text-slate-100 text-xs sm:text-sm font-medium transition-colors"
              >
                <ShieldAlert className="w-4 h-4 text-amber-400" />
                Predictive Maintenance
              </button>
            </div>
          </div>
        </div>
      </section>

      {/* Compact Live Network Status Strip */}
      <section className="grid grid-cols-2 lg:grid-cols-5 gap-3">
        <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-3.5">
          <p className="text-[11px] uppercase tracking-wider text-slate-400">Metro Lines</p>
          <p className="mt-1 text-xl font-semibold text-slate-100 tabular-nums">
            {lines.length > 0 ? lines.length : '—'}
          </p>
          <div className="mt-1 flex flex-wrap gap-1.5 text-[10px]">
            {lines.map((l) => (
              <span
                key={l.code}
                className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded bg-navy-950 border border-slate-800 text-slate-300"
              >
                <span className="w-1.5 h-1.5 rounded-full" style={{ backgroundColor: l.colorHex }} />
                {l.code}
              </span>
            ))}
          </div>
        </div>

        <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-3.5">
          <p className="text-[11px] uppercase tracking-wider text-slate-400">Stations</p>
          <p className="mt-1 text-xl font-semibold text-slate-100 tabular-nums">
            {stations.length > 0 ? stations.length : '—'}
          </p>
          <p className="mt-1 text-[11px] text-slate-500">1 Transfer Hub (Central)</p>
        </div>

        <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-3.5">
          <p className="text-[11px] uppercase tracking-wider text-slate-400">Fleet Readiness</p>
          <p className="mt-1 text-xl font-semibold text-cyan-300 tabular-nums">
            {trains.length > 0 ? `${activeCount} Active` : '—'}
          </p>
          <p className="mt-1 text-[11px] text-slate-500">
            {trains.length > 0 ? `${standbyCount} Standby in depot` : 'Awaiting /api/network'}
          </p>
        </div>

        <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-3.5">
          <p className="text-[11px] uppercase tracking-wider text-slate-400">Waiting Passengers</p>
          <p className="mt-1 text-xl font-semibold text-slate-100 tabular-nums">
            {waitingTotal != null ? waitingTotal : '—'}
          </p>
          <p className="mt-1 text-[11px] text-slate-500">
            {simState ? `Tick ${simState.currentTick} • ${simState.simClockTime}` : 'No simulation snapshot'}
          </p>
        </div>

        <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-3.5 col-span-2 lg:col-span-1">
          <p className="text-[11px] uppercase tracking-wider text-slate-400">System Health</p>
          <p
            className={`mt-1 text-xl font-semibold tabular-nums ${
              disruptionsCount > 0 ? 'text-amber-300' : 'text-teal-300'
            }`}
          >
            {disruptionsCount > 0 ? `${disruptionsCount} Active` : 'Nominal'}
          </p>
          <p className="mt-1 text-[11px] text-slate-500">{alerts.length} alert(s) logged</p>
        </div>
      </section>

      {/* Station, Passenger & Control Center Visual Feature Cards */}
      <section className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {FEATURE_CARDS.map((card) => {
          const Icon = card.icon;
          return (
            <button
              key={card.id}
              type="button"
              onClick={() => onNavigate(card.id)}
              className="group text-left rounded-xl overflow-hidden bg-navy-900 border border-slate-800/90 hover:border-cyan-500/50 transition-all flex flex-col"
            >
              <div className="relative h-40 overflow-hidden bg-navy-950">
                <img
                  src={card.image}
                  alt={card.title}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300 opacity-90"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-navy-900 via-navy-900/20 to-transparent" />
                <span className="absolute top-3 left-3 p-2 rounded-lg bg-navy-950/80 border border-slate-700/80 text-cyan-400">
                  <Icon className="w-4 h-4" />
                </span>
              </div>
              <div className="p-4 flex-1 flex flex-col justify-between gap-3">
                <div>
                  <h3 className="text-sm font-semibold text-slate-100 group-hover:text-cyan-300 transition-colors">
                    {card.title}
                  </h3>
                  <p className="mt-1 text-xs text-slate-400 leading-relaxed">
                    {card.description}
                  </p>
                </div>
                <span className="inline-flex items-center gap-1.5 text-xs font-medium text-teal-300">
                  {card.cta}
                  <ArrowRight className="w-3.5 h-3.5 group-hover:translate-x-0.5 transition-transform" />
                </span>
              </div>
            </button>
          );
        })}
      </section>

      {/* Live Fleet Overview Snapshot */}
      <section className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-slate-100 flex items-center gap-2">
              <TrainFront className="w-4 h-4 text-cyan-400" />
              Network Fleet Snapshot
            </h3>
            <p className="text-xs text-slate-500">
              Live status sourced strictly from {isPreview ? 'Sample Preview dataset' : 'GET /api/network & simulation state'}
            </p>
          </div>
          <button
            type="button"
            onClick={() => onNavigate('map')}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-navy-800 hover:bg-navy-700 border border-slate-700 text-xs text-slate-200"
          >
            <Users className="w-3.5 h-3.5 text-teal-300" />
            Full Train Overview
          </button>
        </div>

        {trains.length === 0 ? (
          <p className="text-xs text-slate-500 py-4 text-center">
            Waiting for backend fleet data from <span className="font-mono">GET /api/network</span>.
          </p>
        ) : (
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 xl:grid-cols-6 gap-2.5">
            {trains.map((t) => {
              const mlPred = riskByTrain.get(t.trainCode);
              const risk = mlPred?.riskLevel || t.riskLevel || 'N/A';
              const status = t.status || t.defaultStatus || 'UNKNOWN';
              const isBlue = t.lineCode === 'BLUE';
              const loadPct = t.loadFactorPct != null ? Math.round(t.loadFactorPct) : null;
              return (
                <div
                  key={t.trainCode}
                  className="rounded-lg bg-navy-950 border border-slate-800/90 p-2.5 space-y-1.5"
                >
                  <div className="flex items-center justify-between gap-1">
                    <span className="inline-flex items-center gap-1.5 text-xs font-mono font-semibold text-slate-100">
                      <span
                        className={`w-2 h-2 rounded-full ${isBlue ? 'bg-blue-500' : 'bg-red-500'}`}
                      />
                      {t.trainCode}
                    </span>
                    <span
                      className={`px-1.5 py-0.5 rounded-full border text-[9px] font-semibold ${getRiskBadgeClasses(
                        risk
                      )}`}
                    >
                      {risk}
                    </span>
                  </div>
                  <div className="flex items-center justify-between text-[10px] text-slate-400">
                    <span>{status}</span>
                    <span className="tabular-nums">
                      {loadPct != null ? `${loadPct}%` : `${t.capacity} cap`}
                    </span>
                  </div>
                  {t.currentStationCode && (
                    <p className="text-[10px] text-slate-500 font-mono truncate">
                      {t.currentStationCode}
                      {t.nextStationCode ? ` → ${t.nextStationCode}` : ''}
                    </p>
                  )}
                  {mlPred && (
                    <p className="text-[10px] text-cyan-300 tabular-nums">
                      Risk {formatNumber(mlPred.failureProbability * 100, 0)}%
                    </p>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}
