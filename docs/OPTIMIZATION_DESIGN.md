# Optimization Engine Contract — Deterministic Scheduling & Standby Dispatch

> **Current Phase (Hour 0–2):** Mathematical contract only. Implementation begins in Hour 14–18 inside `OptimizationService`.
> **Guarantee:** Every recommendation uses **deterministic mathematical calculations and simulated lookahead scoring**—never random values.
> **Assumptions:** All operational parameters (`C=300`, `ρ_target=0.80`, `h_min=2.0`, `h_max=10.0`, cost weights `w1–w4`) are clearly labeled **hackathon demo assumptions**, not real Chennai Metro operational rules.

---

## 1. Optimization Inputs

For a target line (`BLUE` or `RED`) at simulation tick $t$:

| Symbol | JSON / Code Field | Meaning (Demo Assumption) |
|---|---|---|
| $C$ | `trainCapacity` | Max passengers per train (`300`) |
| $\rho_{\text{target}}$ | `targetLoadFactor` | Comfortable target occupancy (`0.80`, i.e., `240` pax) |
| $T_{\text{cycle}}$ | `roundTripMin` | Full line cycle time (`36.0` Blue, `34.0` Red) |
| $h_{\text{cur}}$ | `currentHeadwayMin` | Current active headway (min) |
| $h_{\min}, h_{\max}$ | `minHeadwayMin`, `maxHeadwayMin` | Signaling floor (`2.0`) & service ceiling (`10.0`) |
| $N_{\text{healthy}}$ | `healthyActiveTrains` | Active trains excluding `DISABLED` / `MAINTENANCE` |
| $S_{\text{avail}}$ | `standbyAvailable` | Standby trains currently available in depot (`0..2`) |
| $\lambda_{\max}$ | `peakArrivalRatePerMin` | Busiest station arrival rate (pax/min) under active scenario |
| $Q_s$ | `waitingPassengers` | Current waiting queue at each station $s$ |

---

## 2. Core Mathematical Formulas

### A. Capacity-Required Headway
Minimum frequency required so arriving passengers do not exceed target train load:

$$h_{\text{cap}} = \frac{C \cdot \rho_{\text{target}}}{\max(\lambda_{\max},\; 1)}$$

*Demo Example:* With $C = 300$, $\rho_{\text{target}} = 0.80$, $\lambda_{\max} = 68\text{ pax/min}$ → $h_{\text{cap}} = 240 / 68 = 3.53\text{ min}$.

### B. Fleet-Constrained Minimum Headway
Fastest headway physically achievable given $N_{\text{healthy}}$ active trains plus $k$ deployed standby trains:

$$h_{\text{fleet}}(k) = \frac{T_{\text{cycle}}}{N_{\text{healthy}} + k}$$

### C. Feasible Headway Range
Every candidate plan $(k, h)$ must satisfy:

$$k \in \{0, 1, \dots, S_{\text{avail}}\}$$

$$\max(h_{\min},\; h_{\text{fleet}}(k)) \le h \le h_{\max}$$

Candidate headways are evaluated in **0.5-minute increments** (`2.0, 2.5, 3.0, ..., 10.0`).

### D. Passenger Waiting-Time & Denied Boarding Estimation
For each station $s$ across a lookahead horizon (`horizonTicks = 30` min), with incoming arrivals $A_s = Q_s + a_s \cdot h$ and remaining train capacity $R = \max(0, C - O_{\text{onboard}})$:

- Boarded passengers: $B_s = \min(A_s,\; R)$
- Left behind (denied boarding): $L_s = A_s - B_s$
- Expected station wait time (random-arrival half-headway + extra headway penalty for passengers who miss the train):

$$W_s = \frac{h}{2} + \frac{L_s}{\max(1,\; A_s)} \cdot h$$

### E. Cost Function $J(k, h)$
Each feasible candidate plan $(k, h)$ is scored using a transparent weighted objective function (lower is better):

$$J(k, h) = w_1 \cdot \overline{W} + w_2 \cdot \sum_{s} \max(0,\; \text{load}_s - \rho_{\text{target}})^2 + w_3 \cdot \frac{\text{denied\_boardings}}{10} + w_4 \cdot k$$

**Initial Demo Weights (configurable in `application.properties`):**
- $w_1 = 2.0$ — average passenger wait time penalty (min)
- $w_2 = 50.0$ — quadratic overcrowding penalty above $\rho_{\text{target}}$
- $w_3 = 1.5$ — denied boarding penalty (per 10 left-behind passengers)
- $w_4 = 0.8$ — fleet / energy cost per deployed standby train

The plan $(k^*, h^*)$ minimizing $J(k, h)$ is selected.

---

## 3. Breakdown & Predictive Swap Rules

- **If a train is `DISABLED` (`TRAIN_BREAKDOWN`):** Exclude it from $N_{\text{healthy}}$ when computing $h_{\text{fleet}}(k)$ and prioritize deploying standby train(s) to restore headway.
- **If a train has `riskLevel = HIGH` (`failureProbability >= 0.70`) and standby capacity exists:** Recommend swapping the high-risk train out for maintenance in `actionSummary`.

---

## 4. Before / After KPI Comparison

The optimizer evaluates **two** identical in-memory lookahead simulations over `horizonTicks`:
1. **Baseline:** current headway $h_{\text{cur}}$ and $k = 0$ standby deployments.
2. **Optimized:** winning headway $h^*$ and $k^*$ standby deployments.

Computed KPI delta:
```text
waitReductionPct = ((beforeAvgWaitMin - afterAvgWaitMin) / max(beforeAvgWaitMin, 0.01)) * 100
```
No database writes occur to simulation state tables during `preview`.

---

## 5. Preview & Apply Workflow

1. **Preview (`POST /api/optimization/preview`)**
   - Reads current run state, queues, active disruptions, and healthy fleet counts.
   - Runs candidate search and baseline-vs-optimized lookahead.
   - Stores one row in `optimization_results` with `status = PREVIEW`.
   - Returns full recommendation, `kpiComparison`, and `formulaBreakdown`.
2. **Apply (`POST /api/optimization/apply`)**
   - Validates `optimization_results.status == PREVIEW`.
   - Updates `simulation_runs.blue_headway_min` or `red_headway_min` to `recommendedHeadwayMin`.
   - Activates `standbyTrainsToDeploy` standby train(s) onto the line at the terminal station.
   - Marks `optimization_results.status = APPLIED` and sets `applied_at`.
   - Flags `simulation_states.optimization_applied = true` on the tick and creates an `OPTIMIZATION_APPLIED` (`INFO`) alert.

---

## 6. Input & Output JSON Structures

### Input (`POST /api/optimization/preview`)
```json
{
  "runId": 1,
  "lineCode": "BLUE",
  "horizonTicks": 30,
  "targetLoadFactor": 0.80
}
```

### Output (`POST /api/optimization/preview`)
```json
{
  "optimizationId": 4,
  "runId": 1,
  "lineCode": "BLUE",
  "tick": 15,
  "status": "PREVIEW",
  "triggerReason": "PEAK_CROWDING",
  "currentHeadwayMin": 6.0,
  "recommendedHeadwayMin": 3.5,
  "standbyTrainsToDeploy": 1,
  "costScoreBefore": 62.45,
  "costScoreAfter": 19.82,
  "actionSummary": "Reduce Blue Line headway from 6.0 to 3.5 min and deploy 1 standby train (SP-01).",
  "kpiComparison": {
    "beforeAvgWaitMin": 7.4,
    "afterAvgWaitMin": 4.1,
    "waitReductionPct": 44.6,
    "beforeMaxLoadPct": 100.0,
    "afterMaxLoadPct": 78.3,
    "beforeDeniedBoardings": 42,
    "afterDeniedBoardings": 0
  },
  "formulaBreakdown": {
    "peakArrivalRatePerMin": 68.0,
    "trainCapacity": 300,
    "targetLoadFactor": 0.80,
    "capacityHeadwayMin": 3.53,
    "fleetMinHeadwayMin": 6.00,
    "healthyActiveTrains": 5,
    "standbyAvailable": 1,
    "roundTripMin": 36.0
  }
}
```
