/**
 * ISOLATED SAMPLE PREVIEW DATASET (Demo / Presentation Mode ONLY).
 *
 * Strict separation rules:
 * - Only rendered when the user explicitly toggles "Sample Preview" mode in TopBar.
 * - Never merged with, written to, or displayed inside "Live API" mode.
 * - Uses synthetic station names and demo assumptions matching docs/JSON_DATA_CONTRACTS.md
 *   (NOT real Chennai Metro operational data or real-world failure statistics).
 */

export const SAMPLE_NETWORK = {
  lines: [
    {
      id: 1,
      code: 'BLUE',
      name: 'Blue Line',
      colorHex: '#3b82f6',
      baseHeadwayMin: 6.0,
      minHeadwayMin: 2.0,
      maxHeadwayMin: 10.0,
      roundTripMin: 36.0,
    },
    {
      id: 2,
      code: 'RED',
      name: 'Red Line',
      colorHex: '#ef4444',
      baseHeadwayMin: 6.0,
      minHeadwayMin: 2.0,
      maxHeadwayMin: 10.0,
      roundTripMin: 34.0,
    },
  ],
  stations: [
    // Blue Line (west-to-east diagonal / horizontal corridor)
    { id: 1, lineId: 1, lineCode: 'BLUE', stationCode: 'BL-01', name: 'Northgate', sequenceOrder: 1, platformCapacity: 250, baseArrivalRate: 12, isInterchange: false, interchangeGroup: null, mapX: 95, mapY: 110 },
    { id: 2, lineId: 1, lineCode: 'BLUE', stationCode: 'BL-02', name: 'Tech Park', sequenceOrder: 2, platformCapacity: 250, baseArrivalRate: 20, isInterchange: false, interchangeGroup: null, mapX: 255, mapY: 160 },
    { id: 3, lineId: 1, lineCode: 'BLUE', stationCode: 'BL-03', name: 'Central Interchange', sequenceOrder: 3, platformCapacity: 400, baseArrivalRate: 22, isInterchange: true, interchangeGroup: 'HUB_CENTRAL', mapX: 420, mapY: 235 },
    { id: 4, lineId: 1, lineCode: 'BLUE', stationCode: 'BL-04', name: 'City Hall', sequenceOrder: 4, platformCapacity: 250, baseArrivalRate: 16, isInterchange: false, interchangeGroup: null, mapX: 575, mapY: 195 },
    { id: 5, lineId: 1, lineCode: 'BLUE', stationCode: 'BL-05', name: 'Riverfront', sequenceOrder: 5, platformCapacity: 250, baseArrivalRate: 14, isInterchange: false, interchangeGroup: null, mapX: 690, mapY: 145 },
    { id: 6, lineId: 1, lineCode: 'BLUE', stationCode: 'BL-06', name: 'Airport Terminal', sequenceOrder: 6, platformCapacity: 250, baseArrivalRate: 18, isInterchange: false, interchangeGroup: null, mapX: 765, mapY: 95 },
    // Red Line (southwest-to-northeast crossing Central Interchange)
    { id: 7, lineId: 2, lineCode: 'RED', stationCode: 'RD-01', name: 'Westgate', sequenceOrder: 1, platformCapacity: 250, baseArrivalRate: 11, isInterchange: false, interchangeGroup: null, mapX: 95, mapY: 385 },
    { id: 8, lineId: 2, lineCode: 'RED', stationCode: 'RD-02', name: 'University', sequenceOrder: 2, platformCapacity: 250, baseArrivalRate: 19, isInterchange: false, interchangeGroup: null, mapX: 260, mapY: 325 },
    { id: 9, lineId: 2, lineCode: 'RED', stationCode: 'RD-03', name: 'Central Hub (Red)', sequenceOrder: 3, platformCapacity: 400, baseArrivalRate: 21, isInterchange: true, interchangeGroup: 'HUB_CENTRAL', mapX: 420, mapY: 265 },
    { id: 10, lineId: 2, lineCode: 'RED', stationCode: 'RD-04', name: 'Market Square', sequenceOrder: 4, platformCapacity: 250, baseArrivalRate: 17, isInterchange: false, interchangeGroup: null, mapX: 565, mapY: 325 },
    { id: 11, lineId: 2, lineCode: 'RED', stationCode: 'RD-05', name: 'Stadium', sequenceOrder: 5, platformCapacity: 250, baseArrivalRate: 15, isInterchange: false, interchangeGroup: null, mapX: 680, mapY: 375 },
    { id: 12, lineId: 2, lineCode: 'RED', stationCode: 'RD-06', name: 'Harbor End', sequenceOrder: 6, platformCapacity: 250, baseArrivalRate: 10, isInterchange: false, interchangeGroup: null, mapX: 765, mapY: 410 },
  ],
  routeConnections: [
    // Blue Line
    { id: 1, lineCode: 'BLUE', fromStationCode: 'BL-01', toStationCode: 'BL-02', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 1.9, isBlocked: false },
    { id: 2, lineCode: 'BLUE', fromStationCode: 'BL-02', toStationCode: 'BL-03', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 1.8, isBlocked: false },
    { id: 3, lineCode: 'BLUE', fromStationCode: 'BL-03', toStationCode: 'BL-04', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 1.7, isBlocked: false },
    { id: 4, lineCode: 'BLUE', fromStationCode: 'BL-04', toStationCode: 'BL-05', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 2.0, isBlocked: false },
    { id: 5, lineCode: 'BLUE', fromStationCode: 'BL-05', toStationCode: 'BL-06', connectionType: 'TRACK', travelTimeMin: 4, distanceKm: 2.5, isBlocked: false },
    // Red Line
    { id: 6, lineCode: 'RED', fromStationCode: 'RD-01', toStationCode: 'RD-02', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 1.8, isBlocked: false },
    { id: 7, lineCode: 'RED', fromStationCode: 'RD-02', toStationCode: 'RD-03', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 1.9, isBlocked: false },
    { id: 8, lineCode: 'RED', fromStationCode: 'RD-03', toStationCode: 'RD-04', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 1.6, isBlocked: false },
    { id: 9, lineCode: 'RED', fromStationCode: 'RD-04', toStationCode: 'RD-05', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 1.9, isBlocked: false },
    { id: 10, lineCode: 'RED', fromStationCode: 'RD-05', toStationCode: 'RD-06', connectionType: 'TRACK', travelTimeMin: 3, distanceKm: 2.1, isBlocked: false },
    // Hub transfer link
    { id: 11, lineCode: null, fromStationCode: 'BL-03', toStationCode: 'RD-03', connectionType: 'TRANSFER', travelTimeMin: 2, distanceKm: 0.2, isBlocked: false },
  ],
  trains: [
    { id: 1, trainCode: 'B-01', lineCode: 'BLUE', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 2, trainCode: 'B-02', lineCode: 'BLUE', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 3, trainCode: 'B-03', lineCode: 'BLUE', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 4, trainCode: 'B-04', lineCode: 'BLUE', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 5, trainCode: 'B-05', lineCode: 'BLUE', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 6, trainCode: 'SP-01', lineCode: 'BLUE', capacity: 300, isStandby: true, defaultStatus: 'STANDBY' },
    { id: 7, trainCode: 'R-01', lineCode: 'RED', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 8, trainCode: 'R-02', lineCode: 'RED', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 9, trainCode: 'R-03', lineCode: 'RED', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 10, trainCode: 'R-04', lineCode: 'RED', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 11, trainCode: 'R-05', lineCode: 'RED', capacity: 300, isStandby: false, defaultStatus: 'ACTIVE' },
    { id: 12, trainCode: 'SP-02', lineCode: 'RED', capacity: 300, isStandby: true, defaultStatus: 'STANDBY' },
  ],
};

export const SAMPLE_SIM_STATE = {
  runId: 0,
  name: 'Sample Preview (PEAK_HOUR)',
  scenario: 'PEAK_HOUR',
  status: 'PAUSED',
  currentTick: 18,
  simClockTime: '08:18',
  blueHeadwayMin: 6.0,
  redHeadwayMin: 6.0,
  kpis: {
    avgWaitTimeMin: 6.8,
    maxTrainLoadPct: 98.7,
    avgTrainLoadPct: 76.4,
    avgCrowdingPct: 58.2,
    totalWaitingPassengers: 1945,
    deniedBoardingsTick: 14,
    deniedBoardingsTotal: 38,
    activeDisruptions: 1,
    highRiskTrains: 1,
  },
  passengerQueues: [
    { stationId: 1, stationCode: 'BL-01', stationName: 'Northgate', lineCode: 'BLUE', waitingPassengers: 88, platformCapacity: 250, arrivedThisTick: 18, boardedThisTick: 16, alightedThisTick: 5, deniedBoardings: 0, crowdingPct: 35.2, avgWaitMin: 3.1 },
    { stationId: 2, stationCode: 'BL-02', stationName: 'Tech Park', lineCode: 'BLUE', waitingPassengers: 214, platformCapacity: 250, arrivedThisTick: 46, boardedThisTick: 34, alightedThisTick: 14, deniedBoardings: 8, crowdingPct: 85.6, avgWaitMin: 8.4 },
    { stationId: 3, stationCode: 'BL-03', stationName: 'Central Interchange', lineCode: 'BLUE', waitingPassengers: 332, platformCapacity: 400, arrivedThisTick: 52, boardedThisTick: 40, alightedThisTick: 32, deniedBoardings: 6, crowdingPct: 83.0, avgWaitMin: 9.1 },
    { stationId: 4, stationCode: 'BL-04', stationName: 'City Hall', lineCode: 'BLUE', waitingPassengers: 148, platformCapacity: 250, arrivedThisTick: 28, boardedThisTick: 26, alightedThisTick: 18, deniedBoardings: 0, crowdingPct: 59.2, avgWaitMin: 5.2 },
    { stationId: 5, stationCode: 'BL-05', stationName: 'Riverfront', lineCode: 'BLUE', waitingPassengers: 102, platformCapacity: 250, arrivedThisTick: 20, boardedThisTick: 20, alightedThisTick: 16, deniedBoardings: 0, crowdingPct: 40.8, avgWaitMin: 3.6 },
    { stationId: 6, stationCode: 'BL-06', stationName: 'Airport Terminal', lineCode: 'BLUE', waitingPassengers: 118, platformCapacity: 250, arrivedThisTick: 24, boardedThisTick: 22, alightedThisTick: 28, deniedBoardings: 0, crowdingPct: 47.2, avgWaitMin: 3.9 },
    { id: 7, stationId: 7, stationCode: 'RD-01', stationName: 'Westgate', lineCode: 'RED', waitingPassengers: 74, platformCapacity: 250, arrivedThisTick: 15, boardedThisTick: 15, alightedThisTick: 4, deniedBoardings: 0, crowdingPct: 29.6, avgWaitMin: 3.0 },
    { stationId: 8, stationCode: 'RD-02', stationName: 'University', lineCode: 'RED', waitingPassengers: 186, platformCapacity: 250, arrivedThisTick: 39, boardedThisTick: 35, alightedThisTick: 12, deniedBoardings: 0, crowdingPct: 74.4, avgWaitMin: 6.4 },
    { stationId: 9, stationCode: 'RD-03', stationName: 'Central Hub (Red)', lineCode: 'RED', waitingPassengers: 304, platformCapacity: 400, arrivedThisTick: 48, boardedThisTick: 42, alightedThisTick: 26, deniedBoardings: 0, crowdingPct: 76.0, avgWaitMin: 7.2 },
    { stationId: 10, stationCode: 'RD-04', stationName: 'Market Square', lineCode: 'RED', waitingPassengers: 162, platformCapacity: 250, arrivedThisTick: 31, boardedThisTick: 29, alightedThisTick: 19, deniedBoardings: 0, crowdingPct: 64.8, avgWaitMin: 5.5 },
    { stationId: 11, stationCode: 'RD-05', stationName: 'Stadium', lineCode: 'RED', waitingPassengers: 129, platformCapacity: 250, arrivedThisTick: 25, boardedThisTick: 23, alightedThisTick: 14, deniedBoardings: 0, crowdingPct: 51.6, avgWaitMin: 4.3 },
    { stationId: 12, stationCode: 'RD-06', stationName: 'Harbor End', lineCode: 'RED', waitingPassengers: 88, platformCapacity: 250, arrivedThisTick: 14, boardedThisTick: 14, alightedThisTick: 22, deniedBoardings: 0, crowdingPct: 35.2, avgWaitMin: 3.2 },
  ],
  trains: [
    { trainId: 1, trainCode: 'B-01', lineCode: 'BLUE', status: 'ACTIVE', isStandby: false, currentStationCode: 'BL-01', nextStationCode: 'BL-02', direction: 'FORWARD', progressPct: 55, onboardPassengers: 192, capacity: 300, loadFactorPct: 64.0, delayMin: 0, failureProbability: 0.12, riskLevel: 'LOW' },
    { trainId: 2, trainCode: 'B-02', lineCode: 'BLUE', status: 'DELAYED', isStandby: false, currentStationCode: 'BL-02', nextStationCode: 'BL-03', direction: 'FORWARD', progressPct: 68, onboardPassengers: 296, capacity: 300, loadFactorPct: 98.7, delayMin: 3.5, failureProbability: 0.76, riskLevel: 'HIGH' },
    { trainId: 3, trainCode: 'B-03', lineCode: 'BLUE', status: 'BOARDING', isStandby: false, currentStationCode: 'BL-04', nextStationCode: 'BL-05', direction: 'FORWARD', progressPct: 12, onboardPassengers: 254, capacity: 300, loadFactorPct: 84.7, delayMin: 1.0, failureProbability: 0.31, riskLevel: 'LOW' },
    { trainId: 4, trainCode: 'B-04', lineCode: 'BLUE', status: 'ACTIVE', isStandby: false, currentStationCode: 'BL-05', nextStationCode: 'BL-06', direction: 'FORWARD', progressPct: 48, onboardPassengers: 174, capacity: 300, loadFactorPct: 58.0, delayMin: 0, failureProbability: 0.44, riskLevel: 'MEDIUM' },
    { trainId: 5, trainCode: 'B-05', lineCode: 'BLUE', status: 'ACTIVE', isStandby: false, currentStationCode: 'BL-04', nextStationCode: 'BL-03', direction: 'REVERSE', progressPct: 35, onboardPassengers: 221, capacity: 300, loadFactorPct: 73.7, delayMin: 0, failureProbability: 0.22, riskLevel: 'LOW' },
    { trainId: 6, trainCode: 'SP-01', lineCode: 'BLUE', status: 'STANDBY', isStandby: true, currentStationCode: 'BL-01', nextStationCode: null, direction: 'FORWARD', progressPct: 0, onboardPassengers: 0, capacity: 300, loadFactorPct: 0, delayMin: 0, failureProbability: 0.05, riskLevel: 'LOW' },
    { trainId: 7, trainCode: 'R-01', lineCode: 'RED', status: 'ACTIVE', isStandby: false, currentStationCode: 'RD-01', nextStationCode: 'RD-02', direction: 'FORWARD', progressPct: 72, onboardPassengers: 185, capacity: 300, loadFactorPct: 61.7, delayMin: 0, failureProbability: 0.19, riskLevel: 'LOW' },
    { trainId: 8, trainCode: 'R-02', lineCode: 'RED', status: 'BOARDING', isStandby: false, currentStationCode: 'RD-03', nextStationCode: 'RD-04', direction: 'FORWARD', progressPct: 8, onboardPassengers: 268, capacity: 300, loadFactorPct: 89.3, delayMin: 1.5, failureProbability: 0.52, riskLevel: 'MEDIUM' },
    { trainId: 9, trainCode: 'R-03', lineCode: 'RED', status: 'ACTIVE', isStandby: false, currentStationCode: 'RD-04', nextStationCode: 'RD-05', direction: 'FORWARD', progressPct: 58, onboardPassengers: 234, capacity: 300, loadFactorPct: 78.0, delayMin: 0, failureProbability: 0.27, riskLevel: 'LOW' },
    { trainId: 10, trainCode: 'R-04', lineCode: 'RED', status: 'ACTIVE', isStandby: false, currentStationCode: 'RD-05', nextStationCode: 'RD-06', direction: 'FORWARD', progressPct: 40, onboardPassengers: 146, capacity: 300, loadFactorPct: 48.7, delayMin: 0, failureProbability: 0.15, riskLevel: 'LOW' },
    { trainId: 11, trainCode: 'R-05', lineCode: 'RED', status: 'ACTIVE', isStandby: false, currentStationCode: 'RD-02', nextStationCode: 'RD-01', direction: 'REVERSE', progressPct: 26, onboardPassengers: 204, capacity: 300, loadFactorPct: 68.0, delayMin: 0, failureProbability: 0.24, riskLevel: 'LOW' },
    { trainId: 12, trainCode: 'SP-02', lineCode: 'RED', status: 'STANDBY', isStandby: true, currentStationCode: 'RD-01', nextStationCode: null, direction: 'FORWARD', progressPct: 0, onboardPassengers: 0, capacity: 300, loadFactorPct: 0, delayMin: 0, failureProbability: 0.08, riskLevel: 'LOW' },
  ],
  activeDisruptions: [
    {
      id: 1,
      disruptionType: 'PASSENGER_SURGE',
      severity: 'MEDIUM',
      trainCode: null,
      stationCode: 'BL-02',
      tickStarted: 12,
      description: 'Sample preview: morning commuter surge at Tech Park',
    },
  ],
};

export const SAMPLE_TIMESERIES = [
  { tick: 0, simClockTime: '08:00', scenario: 'NORMAL', avgWaitTimeMin: 3.1, maxTrainLoadPct: 54.0, avgTrainLoadPct: 42.3, avgCrowdingPct: 26.5, totalWaitingPassengers: 640, deniedBoardingsTick: 0, deniedBoardingsTotal: 0, activeDisruptions: 0, highRiskTrains: 0, optimizationApplied: false },
  { tick: 3, simClockTime: '08:03', scenario: 'NORMAL', avgWaitTimeMin: 3.3, maxTrainLoadPct: 58.7, avgTrainLoadPct: 45.8, avgCrowdingPct: 29.4, totalWaitingPassengers: 725, deniedBoardingsTick: 0, deniedBoardingsTotal: 0, activeDisruptions: 0, highRiskTrains: 0, optimizationApplied: false },
  { tick: 6, simClockTime: '08:06', scenario: 'PEAK_HOUR', avgWaitTimeMin: 4.4, maxTrainLoadPct: 71.2, avgTrainLoadPct: 56.1, avgCrowdingPct: 38.9, totalWaitingPassengers: 1080, deniedBoardingsTick: 0, deniedBoardingsTotal: 0, activeDisruptions: 0, highRiskTrains: 0, optimizationApplied: false },
  { tick: 9, simClockTime: '08:09', scenario: 'PEAK_HOUR', avgWaitTimeMin: 5.5, maxTrainLoadPct: 84.5, avgTrainLoadPct: 65.4, avgCrowdingPct: 47.2, totalWaitingPassengers: 1410, deniedBoardingsTick: 4, deniedBoardingsTotal: 4, activeDisruptions: 0, highRiskTrains: 1, optimizationApplied: false },
  { tick: 12, simClockTime: '08:12', scenario: 'PEAK_HOUR', avgWaitTimeMin: 6.4, maxTrainLoadPct: 92.8, avgTrainLoadPct: 72.0, avgCrowdingPct: 53.6, totalWaitingPassengers: 1690, deniedBoardingsTick: 9, deniedBoardingsTotal: 13, activeDisruptions: 1, highRiskTrains: 1, optimizationApplied: false },
  { tick: 15, simClockTime: '08:15', scenario: 'PEAK_HOUR', avgWaitTimeMin: 7.4, maxTrainLoadPct: 100.0, avgTrainLoadPct: 79.8, avgCrowdingPct: 61.5, totalWaitingPassengers: 2015, deniedBoardingsTick: 11, deniedBoardingsTotal: 24, activeDisruptions: 1, highRiskTrains: 1, optimizationApplied: true },
  { tick: 18, simClockTime: '08:18', scenario: 'PEAK_HOUR', avgWaitTimeMin: 6.8, maxTrainLoadPct: 98.7, avgTrainLoadPct: 76.4, avgCrowdingPct: 58.2, totalWaitingPassengers: 1945, deniedBoardingsTick: 14, deniedBoardingsTotal: 38, activeDisruptions: 1, highRiskTrains: 1, optimizationApplied: false },
];

export const SAMPLE_ALERTS = [
  { id: 101, tick: 15, alertType: 'PREDICTIVE_FAILURE', severity: 'CRITICAL', entityType: 'TRAIN', entityRef: 'B-02', message: 'Sample preview: Train B-02 risk score 75.7% (HIGH) — motor temp & vibration elevated.', acknowledged: false },
  { id: 102, tick: 14, alertType: 'OVERCROWDING', severity: 'WARNING', entityType: 'STATION', entityRef: 'BL-02', message: 'Sample preview: Tech Park crowding at 85.6% (214/250 waiting).', acknowledged: false },
  { id: 103, tick: 15, alertType: 'OVERCROWDING', severity: 'WARNING', entityType: 'STATION', entityRef: 'BL-03', message: 'Sample preview: Central Interchange crowding at 83.0% (332/400 waiting).', acknowledged: false },
  { id: 104, tick: 15, alertType: 'OPTIMIZATION_APPLIED', severity: 'INFO', entityType: 'LINE', entityRef: 'BLUE', message: 'Sample preview: Optimization preview computed (6.0 → 3.5 min headway).', acknowledged: true },
];

export const SAMPLE_TELEMETRY_ITEMS = [
  { trainCode: 'B-01', motorTempC: 68.2, brakePressureBar: 7.3, vibrationMmS: 1.9, doorFaultCount: 0, mileageKm: 18420, hoursSinceMaintenance: 94.5 },
  { trainCode: 'B-02', motorTempC: 96.4, brakePressureBar: 5.1, vibrationMmS: 7.8, doorFaultCount: 4, mileageKm: 48250, hoursSinceMaintenance: 312.0 },
  { trainCode: 'B-04', motorTempC: 83.5, brakePressureBar: 6.1, vibrationMmS: 4.9, doorFaultCount: 2, mileageKm: 34100, hoursSinceMaintenance: 240.0 },
  { trainCode: 'R-02', motorTempC: 87.1, brakePressureBar: 5.8, vibrationMmS: 5.4, doorFaultCount: 2, mileageKm: 39800, hoursSinceMaintenance: 265.0 },
  { trainCode: 'R-03', motorTempC: 72.0, brakePressureBar: 6.9, vibrationMmS: 2.6, doorFaultCount: 1, mileageKm: 22600, hoursSinceMaintenance: 138.0 },
];

export const SAMPLE_MAINTENANCE_RESULT = {
  modelSource: 'SAMPLE_PREVIEW',
  modelVersion: 'demo-preview-only',
  predictions: [
    { trainCode: 'B-01', failureProbability: 0.0, riskLevel: 'LOW', topFactors: [] },
    {
      trainCode: 'B-02',
      failureProbability: 0.7571,
      riskLevel: 'HIGH',
      topFactors: ['Elevated motor temperature', 'High vibration reading', 'Low brake pressure', 'Repeated door faults', 'Overdue maintenance hours'],
    },
    { trainCode: 'B-04', failureProbability: 0.4362, riskLevel: 'MEDIUM', topFactors: ['Elevated motor temperature'] },
    { trainCode: 'R-02', failureProbability: 0.5214, riskLevel: 'MEDIUM', topFactors: ['Elevated motor temperature', 'High vibration reading'] },
    { trainCode: 'R-03', failureProbability: 0.142, riskLevel: 'LOW', topFactors: [] },
  ],
};

export const SAMPLE_OPTIMIZATION_PREVIEW = {
  optimizationId: 0,
  runId: 0,
  lineCode: 'BLUE',
  tick: 18,
  status: 'PREVIEW',
  triggerReason: 'PEAK_CROWDING',
  currentHeadwayMin: 6.0,
  recommendedHeadwayMin: 3.5,
  standbyTrainsToDeploy: 1,
  costScoreBefore: 62.45,
  costScoreAfter: 19.82,
  actionSummary:
    'Sample Preview: Reduce Blue Line headway from 6.0 to 3.5 min and deploy standby train SP-01 to relieve Tech Park & Central Interchange.',
  kpiComparison: {
    beforeAvgWaitMin: 7.4,
    afterAvgWaitMin: 4.1,
    waitReductionPct: 44.6,
    beforeMaxLoadPct: 100.0,
    afterMaxLoadPct: 78.3,
    beforeDeniedBoardings: 38,
    afterDeniedBoardings: 0,
  },
  formulaBreakdown: {
    peakArrivalRatePerMin: 68.0,
    trainCapacity: 300,
    targetLoadFactor: 0.8,
    capacityHeadwayMin: 3.53,
    fleetMinHeadwayMin: 6.0,
    healthyActiveTrains: 5,
    standbyAvailable: 1,
    roundTripMin: 36.0,
  },
};
