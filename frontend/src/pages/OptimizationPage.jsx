import OptimizationPanel from '../components/optimization/OptimizationPanel';
import {
  CapacityUtilizationChart,
  HeadwayComparisonChart,
  StandbyRecommendationsCard,
  WaitTimeComparisonChart,
} from '../components/optimization/OptimizationCharts';
import StatusBanner from '../components/dashboard/StatusBanner';

export default function OptimizationPage({ control, view, isPreview }) {
  const { network, simState, optPreview, optError } = view;
  const sourceLabel = isPreview ? 'Sample Preview (Isolated Demo Dataset)' : 'POST /api/optimization/preview';
  const fleet = simState?.trains || network?.trains || [];

  return (
    <div className="space-y-4">
      {isPreview ? (
        <StatusBanner
          tone="info"
          title="Showing Isolated Sample Optimization Preview"
          message="Switch to Live API mode to call POST /api/optimization/preview and POST /api/optimization/apply once implemented on the backend."
        />
      ) : (
        <OptimizationPanel
          simState={simState}
          preview={optPreview}
          comparison={control.optComparison}
          error={optError}
          loading={control.optLoading}
          message={control.optMessage}
          onPreview={control.requestOptimizationPreview}
          onApply={control.applyOptimizationPlan}
          onRefreshComparison={control.loadOptimizationComparison}
        />
      )}

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        <HeadwayComparisonChart preview={optPreview} sourceLabel={sourceLabel} />
        <WaitTimeComparisonChart preview={optPreview} sourceLabel={sourceLabel} />
        <CapacityUtilizationChart preview={optPreview} sourceLabel={sourceLabel} />
      </div>

      <StandbyRecommendationsCard
        preview={optPreview}
        trains={fleet}
        sourceLabel={sourceLabel}
      />
    </div>
  );
}
