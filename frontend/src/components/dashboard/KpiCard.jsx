export default function KpiCard({ title, value, unit, subtitle, icon: Icon, accent = 'cyan', loading = false }) {
  const accentStyles = {
    cyan: 'text-cyan-400 bg-cyan-500/10 border-cyan-500/25',
    teal: 'text-teal-400 bg-teal-500/10 border-teal-500/25',
    amber: 'text-amber-400 bg-amber-500/10 border-amber-500/25',
    red: 'text-red-400 bg-red-500/10 border-red-500/25',
    slate: 'text-slate-400 bg-slate-700/30 border-slate-600/30',
  };

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 flex flex-col justify-between gap-3 hover:border-teal-500/30 transition-colors">
      <div className="flex items-start justify-between gap-2">
        <p className="text-xs font-medium uppercase tracking-wider text-slate-400">
          {title}
        </p>
        {Icon && (
          <div className={`p-2 rounded-lg border ${accentStyles[accent] || accentStyles.cyan}`}>
            <Icon className="w-4 h-4" />
          </div>
        )}
      </div>

      <div>
        {loading ? (
          <div className="h-7 w-20 rounded bg-slate-800 animate-pulse" />
        ) : (
          <p className="text-2xl font-semibold text-slate-100 tabular-nums">
            {value}
            {unit && value !== '—' && (
              <span className="ml-1 text-sm font-normal text-slate-400">{unit}</span>
            )}
          </p>
        )}
        {subtitle && (
          <p className="mt-1 text-xs text-slate-500">{subtitle}</p>
        )}
      </div>
    </div>
  );
}
