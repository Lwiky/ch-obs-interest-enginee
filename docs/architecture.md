# OBS Credit Interest System — Architecture (SDD)

Source of truth: `OBS-ENG-FRD-TEST-2026-V1.0` (FRD in workspace root) and its design deck. This document is the SDD contract for implementation; behavior conflicts are resolved by the FRD decision register (§7).

## System boundary

Single Spring Boot microservice owns the deterministic credit-interest engine, H2 persistence, and REST API. A React SPA consumes the API. No authentication, external GL posting, or overdraft calculation is implemented (FRD §1.2); negative balances return `UNAUTHORIZED_OVERDRAFT_DETECTED` and produce no credit/NCI accrual.

```mermaid
graph LR
  UI[React SPA] -->|REST JSON| API[Spring Boot Controllers]
  API --> CALC[InterestCalculationService]
  API --> OPS[Backdated / Capitalization / Reconciliation]
  CALC --> PRICE[SchemeResolver + RateComposer]
  CALC --> TIER[TierResolver + TierCalculator]
  CALC --> DAY[DayCountStrategy A/B/C/E]
  CALC --> NCI[NciHandler]
  API --> REPO[JPA Repositories]
  OPS --> REPO
  REPO --> H2[(H2 7 tables)]
```

## Deterministic 7-stage pipeline (FRD §2.2)

1. **Validate / ingest** — account id, currency, dates, positive balance, TRB, opening accrual.
2. **Resolve scheme** — account scheme override → account tier override → customer segment → product default; enforce ValidFrom/ValidTo; staff bonus isolation.
3. **Compose rate** — `R_source` (fixing with prior-day fallback) → `R_base = R_source*(1+marginPct)+marginAdd` → `R_tier = R_base*(1+variance)+spread+bonus` → clamp `[minRate,maxRate]`.
4. **Derive factor** — `trunc14(annualRate/denominator)`; denominator by day option: A=360, B=360, C=365 or 366 in leap year, E=365 fixed.
5. **Accrue / slice** — Straight: whole balance at located tier; Multi-Step: slices `[lower,upper]`, compound basis allocation to highest slice.
6. **Split interval** — accrue `[currentDate, nextProcessingDate)`; split at effective rate/balance changes; sum signed sub-accruals.
7. **Operate** — backdated replay delta journals, capitalization instructions, roll-forward reconciliation.

## Arithmetic contract (absolute)

`BigDecimal` only. `DailyFactor` and `CompoundFactor` truncated toward zero at 14 decimals; stored accrual `trunc5(raw)`; display/payout `roundHalfUp(2)`; NCI fee `roundHalfUp(abs(signed))`. Factors and raw amounts serialized as strings in JSON to prevent precision loss.

## Module boundaries

| Module | Responsibility | Golden cases |
| --- | --- | --- |
| `engine/PrecisionUtils` | trunc14/trunc5/round2, ratio checks | all |
| `engine/DayCountStrategy` | A/B/C/E, leap year, interval splitting | TC-012~016 |
| `engine/SchemeResolver` | precedence, override expiry, staff | TC-006,007,011 |
| `engine/RateComposer` | 4-layer pricing, floor/cap, fallback | TC-006,008,009,010,025,026 |
| `engine/TierResolver` | closed-cent intervals, 2D TRB × balance, validation | TC-003,004,006,008 |
| `engine/TierCalculator` | Straight/Multi-Step, Simple/Compound, opening accrual | TC-001~005 |
| `engine/NciHandler` | negative rate on positive balance, exemption, non-netting | TC-017~021 |
| `ops/*` | replay, idempotency, capitalization, reconciliation | TC-022~024 |
| `api/*` | DTO mapping, HTTP errors, test runner | all |

## Decision records (FRD §7, condensed)

- D01 `trunc14` intermediates; 30/360 full month returns analytical 500.00000.
- D02 opening accrual joins compounding basis at highest active tier.
- D03 closed cent intervals; upper = next lower − 0.01.
- D04/D05 staff +1.00% plan up to 4,999,999.99; no stacking with TRB bonus.
- D08/D09 no tier gaps; static effective dates only.
- D10 NCI is `NCI_CHARGE`, never netted. D12 fixed layer order. D14 max 10×10 tiers.

## Non-functional scope

EOD throughput targets in FR-11 are design constraints; this single-node demo does not benchmark 10M accounts. API latency target is 50 ms p99 for inquiry; calculation service is pure/stateless except for persistence of accrual results.
