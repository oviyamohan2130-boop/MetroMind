import {
  Activity,
  BarChart3,
  Home,
  LayoutDashboard,
  Map,
  ShieldAlert,
  Sliders,
  TrainFront,
  X,
} from 'lucide-react';

const NAV_ITEMS = [
  { id: 'home', label: 'Control Home', icon: Home },
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'map', label: 'Live Network', icon: Map },
  { id: 'simulation', label: 'Simulation', icon: Activity },
  { id: 'maintenance', label: 'Predictive Maintenance', icon: ShieldAlert },
  { id: 'optimization', label: 'Optimization', icon: Sliders },
  { id: 'analytics', label: 'Analytics', icon: BarChart3 },
];

export default function Sidebar({ activePage, onSelect, mobileOpen, onClose, alertCount }) {
  return (
    <>
      {mobileOpen && (
        <div
          className="fixed inset-0 z-30 bg-black/60 lg:hidden"
          onClick={onClose}
        />
      )}

      <aside
        className={`fixed lg:static inset-y-0 left-0 z-40 w-64 shrink-0 bg-navy-900 border-r border-slate-800/80 flex flex-col transition-transform duration-200 ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'
        }`}
      >
        <div className="h-16 px-5 flex items-center justify-between border-b border-slate-800/80">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-lg bg-teal-500/15 border border-teal-400/30 flex items-center justify-center">
              <TrainFront className="w-5 h-5 text-cyan-400" />
            </div>
            <div>
              <p className="text-sm font-semibold text-slate-100 tracking-wide">
                MetroMind
              </p>
              <p className="text-[11px] text-teal-400/90 uppercase tracking-wider">
                Control Center
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="lg:hidden p-1 text-slate-400 hover:text-slate-100"
            aria-label="Close navigation"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <nav className="flex-1 p-3 space-y-1">
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = activePage === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  onSelect(item.id);
                  onClose();
                }}
                className={`w-full flex items-center justify-between px-3.5 py-2.5 rounded-lg text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-teal-500/15 text-cyan-300 border border-teal-400/30'
                    : 'text-slate-400 hover:text-slate-100 hover:bg-navy-800/70 border border-transparent'
                }`}
              >
                <span className="flex items-center gap-3">
                  <Icon className="w-4 h-4 shrink-0" />
                  {item.label}
                </span>
                {item.id === 'maintenance' && alertCount > 0 && (
                  <span className="px-2 py-0.5 text-[11px] rounded-full bg-red-500/20 text-red-300 border border-red-500/40">
                    {alertCount}
                  </span>
                )}
              </button>
            );
          })}
        </nav>

        <div className="p-4 border-t border-slate-800/80 text-[11px] text-slate-500 space-y-1">
          <p className="font-medium text-slate-400">Simulated Environment</p>
          <p>Blue &amp; Red Lines • Demo Data Only</p>
        </div>
      </aside>
    </>
  );
}
