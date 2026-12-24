import {
  AlertTriangle,
  Building2,
  Clock,
  ShieldAlert,
  TrainFront,
  Users,
} from 'lucide-react';
import KpiCard from '../components/dashboard/KpiCard';
import StatusBanner from '../components/dashboard/StatusBanner';
import AlertsList from '../components/dashboard/AlertsList';
import {
  PassengerFlowChart,
  StationCrowdingChart,
  TrainStatusChart,
} from '../components/dashboard/OverviewCharts';
import TrainOverviewTable from '../components/dashboard/TrainOverviewTable';
import MetroSvgMap from '../components/metro-map/MetroSvgMap';
import { formatNumber } from '../utils/formatters';

export default function OverviewPage({ control, view, isPreview, onNavigate }) {
  const {
    network,
    networkError,
    networkLoading,
    simState,
    alerts,
    alertsError,
    timeseries,
    timeseriesError,
    maintenanceResult,
  } = view;

  const sourceLabel = isPreview ? 'Sample Preview (Isolated Demo Dataset)' : undefined;

  const activeTrains =
    simState?.trains?.filter((t) => t.status !== 'STANDBY' && t.status !== 'DISABLED').length ??
    network?.trains?.filter((t) => !t.isStandby).length ??
    '—';

  const totalStations = network?.stations?.length ?? '—';
  const passengerCount = simState?.kpis?.totalWaitingPassengers ?? '—';
  const avgWaitTime =
    simState?.kpis?.avgWaitTimeMin != null
      ? formatNumber(simState.kpis.avgWaitTimeMin, 1)
      : '—';
  const activeDisruptions =
    simState?.kpis?.activeDisruptions ??
    simState?.activeDisruptions?.length ??
    '—';
  const highRiskFromMl = maintenanceResult?.predictions?.filter(
    (p) => p.riskLevel === 'HIGH'
  ).length;
  const highRiskTrains =
    simState?.kpis?.highRiskTrains ??
    (highRiskFromMl !== undefined ? highRiskFromMl : '—');

  const fleetForChart = simState?.trains || network?.trains || [];

  return (
    <div className="space-y-4">
      {!isPreview && networkError && (
        <StatusBanner error={networkError} onRetry={control.loadNetwork} />
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-6 gap-3.5">
        <KpiCard
          title="Active Trains"
          value={activeTrains}
          icon={TrainFront}
          accent="cyan"
          loading={networkLoading}
          subtitle={isPreview ? 'Sample Preview' : network ? 'From /api/network' : 'Awaiting API'}
        />
        <KpiCard
          title="Total Stations"
          value={totalStations}
          icon={Building2}
          accent="teal"
          loading={networkLoading}
          subtitle={network ? 'Blue & Red Lines' : 'Awaiting API'}
        />
        <KpiCard
          title="Passenger Count"
          value={passengerCount}
          icon={Users}
          accent="cyan"
          subtitle={simState ? 'Waiting on platforms' : 'Start run to track'}
        />
        <KpiCard
          title="Avg Waiting Time"
          value={avgWaitTime}
          unit="min"
          icon={Clock}
          accent="amber"
          subtitle={simState ? 'Latest tick snapshot' : 'Start run to track'}
        />
        <KpiCard
          title="Active Disruptions"
          value={activeDisruptions}
          icon={AlertTriangle}
          accent={Number(activeDisruptions) > 0 ? 'red' : 'slate'}
          subtitle={simState ? (isPreview ? 'Sample Preview' : 'Reported by backend') : 'Awaiting API'}
        />
        <KpiCard
          title="High-Risk Trains"
          value={highRiskTrains}
          icon={ShieldAlert}
          accent={Number(highRiskTrains) > 0 ? 'red' : 'teal'}
          subtitle={
            maintenanceResult
              ? `${maintenanceResult.modelSource}`
              : simState
                ? 'From simulation state'
                : 'Run maintenance batch'
          }
        />
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-4">
        <div className="xl:col-span-2">
          <PassengerFlowChart
            points={timeseries}
            error={timeseriesError}
            sourceLabel={sourceLabel || 'GET /api/analytics/timeseries'}
          />
        </div>
        <TrainStatusChart
          trains={fleetForChart}
          error={!isPreview && !fleetForChart.length ? networkError : null}
          sourceLabel={sourceLabel || 'GET /api/simulation/runs/{runId}/state'}
        />
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-4">
        <div className="xl:col-span-2">
          <StationCrowdingChart
            queues={simState?.passengerQueues || []}
            error={!isPreview && !simState ? networkError : null}
            sourceLabel={sourceLabel || 'GET /api/simulation/runs/{runId}/state'}
          />
        </div>
        <AlertsList
          alerts={alerts}
          error={alertsError}
          emptyText="No active alerts from GET /api/alerts."
        />
      </div>

      <TrainOverviewTable
        network={network}
        simState={simState}
        maintenanceResult={maintenanceResult}
        title="Live Train Overview"
        compact
      />

      {onNavigate && (
        <div className="flex justify-end">
          <button
            type="button"
            onClick={() => onNavigate('map')}
            className="text-xs font-medium text-cyan-300 hover:text-cyan-200 underline underline-offset-4"
          >
            View all 12 trains &amp; station queues on Live Network &rarr;
          </button>
        </div>
      )}

      <MetroSvgMap
        network={network}
        simState={simState}
        networkError={networkError}
        compact
      />
    </div>
  );
}
