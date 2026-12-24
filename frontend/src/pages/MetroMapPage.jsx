import MetroSvgMap from '../components/metro-map/MetroSvgMap';
import StatusBanner from '../components/dashboard/StatusBanner';
import TrainOverviewTable from '../components/dashboard/TrainOverviewTable';
import { StationCrowdingChart } from '../components/dashboard/OverviewCharts';
import { getCrowdingLabel } from '../utils/formatters';

export default function MetroMapPage({ control, view, isPreview }) {
  const { network, networkError, simState, maintenanceResult } = view;
  const queues = simState?.passengerQueues || [];
  const sourceLabel = isPreview ? 'Sample Preview (Isolated Demo Dataset)' : undefined;

  return (
    <div className="space-y-4">
      {!isPreview && networkError && (
        <StatusBanner error={networkError} onRetry={control.loadNetwork} />
      )}

      <MetroSvgMap network={network} simState={simState} networkError={networkError} />

      <TrainOverviewTable
        network={network}
        simState={simState}
        maintenanceResult={maintenanceResult}
        title="Live Train Overview & Health"
      />

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
        <StationCrowdingChart
          queues={queues}
          error={!isPreview && !simState ? networkError : null}
          sourceLabel={sourceLabel || 'GET /api/simulation/runs/{runId}/state'}
        />

        <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4">
          <h3 className="text-sm font-semibold text-slate-100 mb-3">
            Station Crowding ({queues.length})
          </h3>
          {queues.length === 0 ? (
            <p className="text-xs text-slate-500">
              No station queue snapshot loaded yet. Start a simulation run or switch to Sample Preview.
            </p>
          ) : (
            <div className="overflow-x-auto max-h-64 overflow-y-auto">
              <table className="w-full text-xs text-left">
                <thead className="sticky top-0 bg-navy-900">
                  <tr className="border-b border-slate-800 text-slate-400">
                    <th className="py-2 pr-3">Station</th>
                    <th className="py-2 pr-3">Line</th>
                    <th className="py-2 pr-3">Waiting</th>
                    <th className="py-2 pr-3">Crowding</th>
                    <th className="py-2">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800/70">
                  {queues.map((q) => (
                    <tr key={q.stationCode}>
                      <td className="py-2 pr-3 text-slate-200">
                        <span className="font-mono text-[10px] text-slate-500 mr-1.5">{q.stationCode}</span>
                        {q.stationName}
                      </td>
                      <td className="py-2 pr-3 text-[10px] text-slate-400">{q.lineCode}</td>
                      <td className="py-2 pr-3 tabular-nums text-slate-300">{q.waitingPassengers}</td>
                      <td className="py-2 pr-3 tabular-nums text-slate-300">{Math.round(q.crowdingPct)}%</td>
                      <td className="py-2 text-slate-400">{getCrowdingLabel(q.crowdingPct)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
