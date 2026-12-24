import SimulationControls from '../components/simulation/SimulationControls';
import StatusBanner from '../components/dashboard/StatusBanner';
import { PassengerFlowChart } from '../components/dashboard/OverviewCharts';
import {
  OccupancyTrendChart,
  WaitingTimeTrendChart,
} from '../components/simulation/SimulationCharts';
import AlertsList from '../components/dashboard/AlertsList';

export default function SimulationPage({ control, view, isPreview }) {
  const { simState, simError, alerts, alertsError, timeseries, timeseriesError } = view;
  const sourceLabel = isPreview ? 'Sample Preview (Isolated Demo Dataset)' : undefined;

  return (
    <div className="space-y-4">
      {!isPreview && simError && <StatusBanner error={simError} />}

      {isPreview ? (
        <StatusBanner
          tone="info"
          title="Simulation Controls Disabled in Sample Preview"
          message="Switch to Live API mode to trigger real simulation runs, ticks, scenarios, and disruptions against Spring Boot."
        />
      ) : (
        <SimulationControls
          runId={control.runId}
          network={view.network}
          simState={simState}
          autoPlay={control.autoPlay}
          loading={control.simLoading}
          onStart={control.startSimulation}
          onPause={control.pauseSimulation}
          onTick={control.advanceTick}
          onScenario={control.changeScenario}
          onTriggerBreakdown={control.triggerBreakdown}
          onResolveDisruption={control.resolveDisruption}
        />
      )}

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
        <PassengerFlowChart
          points={timeseries}
          error={timeseriesError}
          sourceLabel={sourceLabel || 'GET /api/analytics/timeseries'}
        />
        <OccupancyTrendChart
          points={timeseries}
          error={timeseriesError}
          sourceLabel={sourceLabel || 'GET /api/analytics/timeseries'}
        />
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-4">
        <div className="xl:col-span-2">
          <WaitingTimeTrendChart
            points={timeseries}
            error={timeseriesError}
            sourceLabel={sourceLabel || 'GET /api/analytics/timeseries'}
          />
        </div>
        <AlertsList
          alerts={alerts}
          error={alertsError}
          emptyText="No simulation alerts reported yet."
        />
      </div>
    </div>
  );
}
