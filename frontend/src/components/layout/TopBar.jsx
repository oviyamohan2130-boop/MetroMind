import { Clock, Eye, Menu, Radio, RefreshCw } from 'lucide-react';

export default function TopBar({
  pageTitle,
  simState,
  autoPlay,
  backendReachable,
  dataMode,
  onDataModeChange,
  onMenuClick,
  onRefresh,
}) {
  const isPreview = dataMode === 'preview';
  const statusLabel = isPreview
    ? 'Sample Preview'
    : backendReachable === null
      ? 'Checking API'
      : backendReachable
        ? 'API Connected'
        : 'API Unreachable';

  const statusClasses = isPreview
    ? 'bg-amber-500/15 text-amber-300 border-amber-500/40'
    : backendReachable === null
      ? 'bg-slate-700/40 text-slate-300 border-slate-600/40'
      : backendReachable
        ? 'bg-teal-500/15 text-teal-300 border-teal-500/40'
        : 'bg-red-500/15 text-red-300 border-red-500/40';

  return (
    <header className="h-16 bg-navy-900/90 backdrop-blur border-b border-slate-800/80 px-4 lg:px-6 flex items-center justify-between gap-4 sticky top-0 z-20">
      <div className="flex items-center gap-3 min-w-0">
        <button
          type="button"
          onClick={onMenuClick}
          className="lg:hidden p-2 rounded-lg text-slate-400 hover:text-slate-100 hover:bg-navy-800"
          aria-label="Open navigation"
        >
          <Menu className="w-5 h-5" />
        </button>
        <div className="min-w-0">
          <h1 className="text-base lg:text-lg font-semibold text-slate-100 truncate">
            {pageTitle}
          </h1>
        </div>
      </div>

      <div className="flex items-center gap-2.5 flex-wrap justify-end">
        {/* Strict Live vs Sample Preview Mode Toggle */}
        <div
          className="inline-flex rounded-lg bg-navy-950 border border-slate-800 p-0.5 text-xs"
          role="group"
          aria-label="Data source mode"
        >
          <button
            type="button"
            onClick={() => onDataModeChange('live')}
            className={`px-2.5 py-1 rounded-md font-medium transition-colors ${
              !isPreview
                ? 'bg-teal-500/20 text-teal-300 border border-teal-500/40'
                : 'text-slate-400 hover:text-slate-200 border border-transparent'
            }`}
          >
            Live API
          </button>
          <button
            type="button"
            onClick={() => onDataModeChange('preview')}
            className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-md font-medium transition-colors ${
              isPreview
                ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                : 'text-slate-400 hover:text-slate-200 border border-transparent'
            }`}
          >
            <Eye className="w-3 h-3" />
            Sample Preview
          </button>
        </div>

        <div className="hidden xl:flex items-center gap-2 px-3 py-1.5 rounded-lg bg-navy-850 border border-slate-800 text-xs text-slate-300">
          <Clock className="w-3.5 h-3.5 text-cyan-400" />
          <span className="font-mono">
            {simState ? `${simState.simClockTime} (Tick ${simState.currentTick})` : 'No Active Run'}
          </span>
        </div>

        {!isPreview && (
          <span
            className={`hidden md:inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full border text-xs font-medium ${
              autoPlay
                ? 'bg-cyan-500/15 text-cyan-300 border-cyan-500/40'
                : 'bg-slate-800/70 text-slate-400 border-slate-700'
            }`}
          >
            <Radio className={`w-3 h-3 ${autoPlay ? 'animate-pulse text-cyan-300' : ''}`} />
            {autoPlay ? 'LIVE' : 'STANDBY'}
          </span>
        )}

        <span
          className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full border text-xs font-medium ${statusClasses}`}
        >
          <span
            className={`w-1.5 h-1.5 rounded-full ${
              isPreview
                ? 'bg-amber-400'
                : backendReachable
                  ? 'bg-teal-400'
                  : backendReachable === false
                    ? 'bg-red-400'
                    : 'bg-slate-400'
            }`}
          />
          {statusLabel}
        </span>

        <button
          type="button"
          onClick={onRefresh}
          className="p-2 rounded-lg bg-navy-850 hover:bg-navy-800 border border-slate-800 text-slate-300 hover:text-cyan-300 transition-colors"
          title="Retry live network connection"
          aria-label="Retry live network connection"
        >
          <RefreshCw className="w-4 h-4" />
        </button>
      </div>
    </header>
  );
}
