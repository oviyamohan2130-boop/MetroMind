import { MapPin } from 'lucide-react';
import { getCrowdingColor, getTrainStatusColor } from '../../utils/formatters';

/**
 * Compute collision-free display coordinates inside the SVG schematic.
 * Visually separates the two Central Interchange platforms (BL-03 & RD-03)
 * while preserving exact backend topology relationships.
 */
function getDisplayCoords(station) {
  if (!station) return { x: 0, y: 0 };
  if (station.stationCode === 'BL-03') {
    return { x: station.mapX, y: station.mapY - 26 };
  }
  if (station.stationCode === 'RD-03') {
    return { x: station.mapX, y: station.mapY + 26 };
  }
  return { x: station.mapX, y: station.mapY };
}

/**
 * Custom SVG Metro Network Map.
 * Renders strictly from GET /api/network topology and GET /api/simulation/runs/{runId}/state.
 * Shows an honest empty grid state if network data is not yet available (no fake trains).
 */
export default function MetroSvgMap({ network, simState, networkError, compact = false }) {
  const stations = network?.stations || [];
  const connections = network?.routeConnections || [];
  const lines = network?.lines || [];
  const queues = simState?.passengerQueues || [];
  const trains = simState?.trains || [];

  const stationByCode = new Map(stations.map((s) => [s.stationCode, s]));
  const lineByCode = new Map(lines.map((l) => [l.code, l]));
  const queueByStationCode = new Map(queues.map((q) => [q.stationCode, q]));

  const hasTopology = stations.length > 0;

  return (
    <div className="rounded-xl bg-navy-900 border border-slate-800/90 p-4 flex flex-col">
      <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
        <div>
          <h3 className="text-sm font-semibold text-slate-100">Live Metro Network Map</h3>
          <p className="text-xs text-slate-500">
            Source: GET /api/network &amp; simulation state
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3 text-[11px] text-slate-400">
          <span className="inline-flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-full bg-blue-500" />
            Blue Line
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-full bg-red-500" />
            Red Line
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-full bg-teal-400" />
            Crowding &lt;50%
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-full bg-amber-400" />
            50–79%
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span className="w-2.5 h-2.5 rounded-full bg-red-400" />
            &ge;80%
          </span>
        </div>
      </div>

      <div
        className={`relative w-full rounded-lg border border-slate-800 bg-navy-950 overflow-hidden ${
          compact ? 'h-80' : 'h-[450px]'
        }`}
      >
        <svg
          viewBox="0 0 860 500"
          className="w-full h-full"
          role="img"
          aria-label="Simulated Metro Network Map"
        >
          <defs>
            <pattern id="metroGrid" width="40" height="40" patternUnits="userSpaceOnUse">
              <path
                d="M 40 0 L 0 0 0 40"
                fill="none"
                stroke="#0f1b2e"
                strokeWidth="1"
              />
            </pattern>
          </defs>
          <rect width="860" height="500" fill="url(#metroGrid)" />

          {/* Connecting Tracks */}
          {connections.map((edge) => {
            const fromStation = stationByCode.get(edge.fromStationCode);
            const toStation = stationByCode.get(edge.toStationCode);
            if (!fromStation || !toStation) return null;

            const from = getDisplayCoords(fromStation);
            const to = getDisplayCoords(toStation);
            const isTransfer = edge.connectionType === 'TRANSFER';
            const lineColor = lineByCode.get(edge.lineCode)?.colorHex || '#38bdf8';

            return (
              <line
                key={edge.id ?? `${edge.fromStationCode}-${edge.toStationCode}-${edge.connectionType}`}
                x1={from.x}
                y1={from.y}
                x2={to.x}
                y2={to.y}
                stroke={edge.isBlocked ? '#ef4444' : isTransfer ? '#94a3b8' : lineColor}
                strokeWidth={isTransfer ? 3 : 6}
                strokeDasharray={isTransfer || edge.isBlocked ? '6 6' : undefined}
                strokeLinecap="round"
                opacity={isTransfer ? 0.7 : 0.88}
              />
            );
          })}

          {/* Stations with collision-free label placement */}
          {stations.map((station) => {
            const { x, y } = getDisplayCoords(station);
            const queue = queueByStationCode.get(station.stationCode);
            const crowdColor = queue ? getCrowdingColor(queue.crowdingPct) : '#64748b';
            const radius = station.isInterchange ? 12 : 9;
            const isRedHub = station.stationCode === 'RD-03';
            const isBlueLine = station.lineCode === 'BLUE';
            // Place Blue labels above/below cleanly so tracks and transfer hub never collide
            const nameY = isRedHub ? y + radius + 16 : y - (radius + 11);
            const metaY = isRedHub ? y + radius + 30 : y + radius + 17;
            const displayLabel =
              station.stationCode === 'BL-03'
                ? 'Central Interchange (Blue)'
                : station.stationCode === 'RD-03'
                  ? 'Central Interchange (Red)'
                  : station.name;

            return (
              <g key={station.stationCode}>
                <circle
                  cx={x}
                  cy={y}
                  r={radius}
                  fill="#0b1220"
                  stroke={crowdColor}
                  strokeWidth={station.isInterchange ? 4 : 3}
                />
                {station.isInterchange && (
                  <circle cx={x} cy={y} r={3.5} fill={isBlueLine ? '#3b82f6' : '#ef4444'} />
                )}
                {/* Subtle dark pill behind labels for crisp legibility */}
                <text
                  x={x}
                  y={nameY}
                  textAnchor="middle"
                  fill="#e2e8f0"
                  fontSize="11"
                  fontWeight="600"
                  paintOrder="stroke"
                  stroke="#060b14"
                  strokeWidth="4"
                  strokeLinejoin="round"
                >
                  {displayLabel}
                </text>
                <text
                  x={x}
                  y={isRedHub ? metaY : station.stationCode === 'BL-03' ? y - (radius + 25) : metaY}
                  textAnchor="middle"
                  fill="#94a3b8"
                  fontSize="10"
                  paintOrder="stroke"
                  stroke="#060b14"
                  strokeWidth="4"
                  strokeLinejoin="round"
                >
                  {queue
                    ? `${station.stationCode} • ${Math.round(queue.crowdingPct)}% (${queue.waitingPassengers})`
                    : station.stationCode}
                </text>
              </g>
            );
          })}

          {/* Live Trains (positioned on tracks with clean pill badge offset away from station text) */}
          {trains.map((train) => {
            const currentStation = stationByCode.get(train.currentStationCode);
            const nextStation = train.nextStationCode ? stationByCode.get(train.nextStationCode) : null;
            if (!currentStation) return null;

            const current = getDisplayCoords(currentStation);
            const next = nextStation ? getDisplayCoords(nextStation) : null;
            const ratio = Math.max(0, Math.min(1, (train.progressPct || 0) / 100));
            const baseX = next ? current.x + (next.x - current.x) * ratio : current.x;
            const baseY = next ? current.y + (next.y - current.y) * ratio : current.y;

            // Offset standby depot trains neatly below their terminus station label
            const x = train.isStandby || train.status === 'STANDBY' ? baseX : baseX;
            const y =
              train.isStandby || train.status === 'STANDBY'
                ? baseY + 42
                : next
                  ? baseY
                  : baseY - 22;

            const fill = getTrainStatusColor(train.status, train.riskLevel);
            const isAlert = train.status === 'DISABLED' || train.riskLevel === 'HIGH';

            return (
              <g key={train.trainCode}>
                {isAlert && (
                  <circle cx={x} cy={y} r={17} fill="none" stroke={fill} strokeWidth="2" opacity="0.6">
                    <animate attributeName="r" from="12" to="22" dur="1.4s" repeatCount="indefinite" />
                    <animate attributeName="opacity" from="0.8" to="0" dur="1.4s" repeatCount="indefinite" />
                  </circle>
                )}
                <rect
                  x={x - 18}
                  y={y - 10}
                  width="36"
                  height="20"
                  rx="5"
                  fill={fill}
                  stroke="#060b14"
                  strokeWidth="2"
                />
                <text
                  x={x}
                  y={y + 3.5}
                  textAnchor="middle"
                  fill="#060b14"
                  fontSize="9"
                  fontWeight="700"
                >
                  {train.trainCode}
                </text>
              </g>
            );
          })}
        </svg>

        {!hasTopology && (
          <div className="absolute inset-0 flex flex-col items-center justify-center bg-navy-950/75 px-6 text-center gap-2">
            <MapPin className="w-8 h-8 text-cyan-500/60" />
            <p className="text-sm font-medium text-slate-200">
              Waiting for Metro Network Topology
            </p>
            <p className="text-xs text-slate-400 max-w-md">
              {networkError
                ? `${networkError.endpoint}: ${networkError.message}`
                : 'Map tracks, stations, and moving trains render automatically from GET /api/network and simulation state responses.'}
            </p>
          </div>
        )}
      </div>
    </div>
  );
}
