import { useMemo, useState } from 'react';
import { Eye } from 'lucide-react';
import Sidebar from './components/layout/Sidebar';
import TopBar from './components/layout/TopBar';
import LandingPage from './pages/LandingPage';
import OverviewPage from './pages/OverviewPage';
import MetroMapPage from './pages/MetroMapPage';
import SimulationPage from './pages/SimulationPage';
import MaintenancePage from './pages/MaintenancePage';
import OptimizationPage from './pages/OptimizationPage';
import AnalyticsPage from './pages/AnalyticsPage';
import { useMetroControl } from './hooks/useMetroControl';
import {
  SAMPLE_ALERTS,
  SAMPLE_MAINTENANCE_RESULT,
  SAMPLE_NETWORK,
  SAMPLE_OPTIMIZATION_PREVIEW,
  SAMPLE_SIM_STATE,
  SAMPLE_TELEMETRY_ITEMS,
  SAMPLE_TIMESERIES,
} from './data/previewSampleData';

const PAGE_TITLES = {
  home: 'Metro Operations Control Center',
  overview: 'Overview Control Center',
  map: 'Live Metro Network',
  simulation: 'Simulation Control',
  maintenance: 'Predictive Maintenance',
  optimization: 'Schedule & Capacity Optimization',
  analytics: 'Network Analytics',
};

export default function App() {
  const [activePage, setActivePage] = useState('home');
  const [mobileOpen, setMobileOpen] = useState(false);
  const [dataMode, setDataMode] = useState('live'); // 'live' | 'preview'
  const control = useMetroControl();

  const isPreview = dataMode === 'preview';

  // Strictly isolated view object: Live API state NEVER mixes with Sample Preview data.
  const view = useMemo(() => {
    if (isPreview) {
      return {
        network: SAMPLE_NETWORK,
        networkError: null,
        networkLoading: false,
        simState: SAMPLE_SIM_STATE,
        simError: null,
        alerts: SAMPLE_ALERTS,
        alertsError: null,
        timeseries: SAMPLE_TIMESERIES,
        timeseriesError: null,
        maintenanceResult: SAMPLE_MAINTENANCE_RESULT,
        telemetryItems: SAMPLE_TELEMETRY_ITEMS,
        optPreview: SAMPLE_OPTIMIZATION_PREVIEW,
        optError: null,
      };
    }

    return {
      network: control.network,
      networkError: control.networkError,
      networkLoading: control.networkLoading,
      simState: control.simState,
      simError: control.simError,
      alerts: control.alerts,
      alertsError: control.alertsError,
      timeseries: control.timeseries,
      timeseriesError: control.timeseriesError,
      maintenanceResult: control.maintenanceResult,
      telemetryItems: null,
      optPreview: control.optPreview,
      optError: control.optError,
    };
  }, [isPreview, control]);

  const renderPage = () => {
    switch (activePage) {
      case 'home':
        return <LandingPage view={view} isPreview={isPreview} onNavigate={setActivePage} />;
      case 'map':
        return <MetroMapPage control={control} view={view} isPreview={isPreview} />;
      case 'simulation':
        return <SimulationPage control={control} view={view} isPreview={isPreview} />;
      case 'maintenance':
        return <MaintenancePage control={control} view={view} isPreview={isPreview} />;
      case 'optimization':
        return <OptimizationPage control={control} view={view} isPreview={isPreview} />;
      case 'analytics':
        return <AnalyticsPage control={control} view={view} isPreview={isPreview} />;
      case 'overview':
      default:
        return <OverviewPage control={control} view={view} isPreview={isPreview} onNavigate={setActivePage} />;
    }
  };

  return (
    <div className="min-h-screen flex bg-navy-950 text-slate-100">
      <Sidebar
        activePage={activePage}
        onSelect={setActivePage}
        mobileOpen={mobileOpen}
        onClose={() => setMobileOpen(false)}
        alertCount={view.alerts.length}
      />

      <div className="flex-1 flex flex-col min-w-0">
        <TopBar
          pageTitle={PAGE_TITLES[activePage]}
          simState={view.simState}
          autoPlay={!isPreview && control.autoPlay}
          backendReachable={control.backendReachable}
          dataMode={dataMode}
          onDataModeChange={setDataMode}
          onMenuClick={() => setMobileOpen(true)}
          onRefresh={control.loadNetwork}
        />

        <main className="flex-1 p-4 lg:p-6 max-w-[1600px] w-full mx-auto space-y-4">
          {isPreview && (
            <div className="rounded-xl border border-amber-500/40 bg-amber-500/10 px-4 py-2.5 flex flex-wrap items-center justify-between gap-2 text-xs text-amber-200">
              <span className="inline-flex items-center gap-2 font-medium">
                <Eye className="w-4 h-4 shrink-0 text-amber-400" />
                <span>
                  <strong>Sample Preview Mode (Isolated Demo Data):</strong> Displaying synthetic values matching{' '}
                  <span className="font-mono">docs/JSON_DATA_CONTRACTS.md</span>. Not live backend responses or real metro data.
                </span>
              </span>
              <button
                type="button"
                onClick={() => setDataMode('live')}
                className="px-2.5 py-1 rounded-lg bg-amber-500/20 hover:bg-amber-500/30 border border-amber-400/40 text-amber-100 font-medium"
              >
                Switch to Live API
              </button>
            </div>
          )}

          {renderPage()}
        </main>
      </div>
    </div>
  );
}
