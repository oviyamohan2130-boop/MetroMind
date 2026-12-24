import { BellOff } from 'lucide-react';
import { getSeverityBadgeClasses } from '../../utils/formatters';

export default function AlertsList({ alerts = [], error, emptyText = 'No alerts reported from backend.' }) {
  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 flex flex-col h-full">
      <div className="flex items-center justify-between mb-3">
        <h3 className="text-sm font-semibold text-slate-100">Active Alerts</h3>
        <span className="text-xs text-slate-400 tabular-nums">{alerts.length}</span>
      </div>

      {error ? (
        <p className="text-xs text-amber-300/90 bg-amber-500/10 border border-amber-500/25 rounded-lg p-3">
          {error.endpoint}: {error.message}
        </p>
      ) : alerts.length === 0 ? (
        <div className="flex-1 flex flex-col items-center justify-center py-8 text-slate-500 gap-2">
          <BellOff className="w-6 h-6 opacity-60" />
          <p className="text-xs text-center">{emptyText}</p>
        </div>
      ) : (
        <div className="space-y-2.5 overflow-y-auto max-h-72 pr-1">
          {alerts.map((alert) => (
            <div
              key={alert.id ?? `${alert.entityRef}-${alert.tick}-${alert.alertType}`}
              className="rounded-lg bg-navy-850 border border-slate-800 p-3 space-y-1.5"
            >
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-medium text-slate-200 truncate">
                  {alert.entityRef} • {alert.alertType}
                </span>
                <span
                  className={`px-2 py-0.5 rounded-full border text-[10px] font-semibold ${getSeverityBadgeClasses(
                    alert.severity
                  )}`}
                >
                  {alert.severity}
                </span>
              </div>
              <p className="text-xs text-slate-400">{alert.message}</p>
              <p className="text-[11px] text-slate-500 font-mono">Tick {alert.tick}</p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
