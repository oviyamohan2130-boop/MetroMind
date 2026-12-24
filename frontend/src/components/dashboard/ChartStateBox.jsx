import { BarChart3 } from 'lucide-react';

/**
 * Reusable empty/pending/error frame so no chart card ever appears blank.
 */
export default function ChartStateBox({ title, subtitle, error, emptyMessage, height = 'h-60' }) {
  return (
    <div className={`${height} flex flex-col items-center justify-center rounded-lg border border-dashed border-slate-700/80 bg-navy-850/40 px-6 text-center gap-2`}>
      <BarChart3 className="w-7 h-7 text-slate-600" />
      <p className="text-xs font-medium text-slate-300">
        {error ? `${error.endpoint}: ${error.message}` : title || 'No live data yet'}
      </p>
      <p className="text-[11px] text-slate-500 max-w-sm">
        {subtitle ||
          emptyMessage ||
          'Switch to Sample Preview in the top bar to inspect layout with isolated demo data, or start the pending backend API.'}
      </p>
    </div>
  );
}
