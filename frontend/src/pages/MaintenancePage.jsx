import FailurePredictionPanel from '../components/maintenance/FailurePredictionPanel';
import {
  RiskComparisonChart,
  SensorBaselineComparisonCard,
  SensorReadingsChart,
} from '../components/maintenance/MaintenanceCharts';
import AlertsList from '../components/dashboard/AlertsList';
import StatusBanner from '../components/dashboard/StatusBanner';

export default function MaintenancePage({ control, view, isPreview }) {
  const { network, maintenanceResult, alerts, alertsError, telemetryItems } = view;
  const predictions = maintenanceResult?.predictions || [];
  const activeTelemetry = isPreview ? telemetryItems || [] : control.lastTelemetryItems || [];
  const maintenanceAlerts = alerts.filter(
    (a) => a.alertType === 'PREDICTIVE_FAILURE' || a.alertType === 'BREAKDOWN'
  );

  const sourceLabel = isPreview
    ? 'Sample Preview (Isolated Demo Dataset)'
    : 'POST /api/maintenance/failure-batch';

  return (
    <div className="space-y-4">
      {isPreview ? (
        <StatusBanner
          tone="info"
          title="Showing Isolated Sample Maintenance Preview (Horizon: Next 60 Simulated Minutes)"
          message="Switch to Live API mode to send live telemetry batches to Spring Boot POST /api/maintenance/failure-batch (FastAPI / JAVA_FALLBACK)."
        />
      ) : (
        <FailurePredictionPanel
          network={network}
          result={control.maintenanceResult}
          error={control.maintenanceError}
          loading={control.maintenanceLoading}
          onEvaluate={control.runFailureBatch}
        />
      )}

      <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
        <RiskComparisonChart
          predictions={predictions}
          sourceLabel={sourceLabel}
        />
        <SensorReadingsChart
          telemetryItems={activeTelemetry}
          sourceLabel={
            isPreview
              ? 'Sample Preview (Isolated Demo Telemetry)'
              : 'Last Submitted Diagnostic Batch'
          }
        />
      </div>

      <SensorBaselineComparisonCard
        telemetryItems={activeTelemetry}
        predictions={predictions}
      />

      <AlertsList
        alerts={maintenanceAlerts}
        error={alertsError}
        emptyText="No predictive maintenance or breakdown alerts from GET /api/alerts yet."
      />
    </div>
  );
}
