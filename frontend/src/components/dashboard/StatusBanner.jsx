import { AlertTriangle, Info, RefreshCw, ServerOff } from 'lucide-react';

export default function StatusBanner({ error, title, message, onRetry, tone = 'warning' }) {
  const isOffline = error?.isOffline;
  const isNotImpl = error?.isNotImplemented;

  const displayTitle =
    title ||
    (isOffline
      ? 'Backend Service Unreachable'
      : isNotImpl
        ? 'Backend Endpoint Pending'
        : 'API Notice');

  const displayMessage =
    message ||
    (error ? `${error.endpoint}: ${error.message}` : 'Waiting for backend response.');

  const classes =
    tone === 'error' || isOffline
      ? 'bg-red-500/10 border-red-500/30 text-red-200'
      : tone === 'info'
        ? 'bg-cyan-500/10 border-cyan-500/30 text-cyan-200'
        : 'bg-amber-500/10 border-amber-500/30 text-amber-200';

  const Icon = isOffline ? ServerOff : tone === 'info' ? Info : AlertTriangle;

  return (
    <div className={`rounded-xl border px-4 py-3 flex items-start justify-between gap-3 ${classes}`}>
      <div className="flex items-start gap-3 min-w-0">
        <Icon className="w-4 h-4 mt-0.5 shrink-0" />
        <div className="text-xs leading-relaxed min-w-0">
          <p className="font-semibold">{displayTitle}</p>
          <p className="opacity-85 break-words">{displayMessage}</p>
        </div>
      </div>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="shrink-0 inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-black/25 hover:bg-black/40 border border-white/15 text-xs font-medium transition-colors"
        >
          <RefreshCw className="w-3 h-3" />
          Retry
        </button>
      )}
    </div>
  );
}
