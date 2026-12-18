# SDD / TDD Test Plan — 26 Golden Scenarios

Workflow per requirement: **red** (write JUnit test with exact FRD expectation) → **green** (minimum implementation) → **refactor** → commit-level verification. Tests must use `BigDecimal` comparisons with exact scales; no floating point.

| TC | Description | Module / expected oracle |
| --- | --- | --- |
| TC-001 | Straight tier, simple, HKD 450k, 2d /365 | TierCalculator: factor `0.00019178082191`, stored `172.60273`, display `172.60` |
| TC-002 | Multi-step simple, 3 slices | TierCalculator: `134.24657` / `134.25` |
| TC-003 | Multi-step compound + opening accrual | CompoundCalculator: `134.64064` / `134.64` |
| TC-004 | Exact tier boundaries | TierResolver: 99,999.99→4% `10.95890`; 100,000.00→5% `13.69863` |
| TC-005 | Zero balance | TierCalculator: `0.00000` |
| TC-006 | 2D CNY quadrants / Act360 | SchemeResolver + RateComposer: 0%, `0.34722`, `0.00111`, `0.36111` |
| TC-007 | Staff salary spread | SchemeResolver: 500k @1.00100%, factor `0.00002742465753`; 6M @0.00100% |
| TC-008 | AUD tiers + account tier override | RateComposer: 0%, 0.00340%, 0.57500%, 1.57500% |
| TC-009 | 4-layer clamp | RateComposer: floor `0.00100%`, stored `0.00277` on 100k |
| TC-010 | Corporate USD derived floor | TierResolver: 35M tier 2, `0.97222` |
| TC-011 | Scheme override expiry | SchemeResolver: 31 Dec 2026 6% → 1 Jan 2027 4% |
| TC-012 | 30/360 full month | DayCount A: `500.00000` |
| TC-013 | Leap vs non-leap Method C | DayCount C: `/365` `13.69863`, `/366` `13.66120` |
| TC-014 | Act/365 fixed on 29 Feb 2024 | DayCount E: `12.32876` / `12.33` |
| TC-015 | 3-day weekend interval | IntervalSplit: `41.09589` / `41.10` |
| TC-016 | Mid-weekend rate change split | IntervalSplit: `10.95890 + 27.39726 = 38.35616` |
| TC-017 | Standard NCI | NciHandler: factor `-0.00001369863013`, `-1.36986`, fee `1.37` |
| TC-018 | Floor prevents NCI | RateComposer: 0.00000% |
| TC-019 | NCI exemption flag | NciHandler: `EXEMPTED`, accrual `0.00000` |
| TC-020 | Positive→negative transition | NciHandler: NCI and OD isolated, no netting |
| TC-021 | Negative balance boundary | API 422 `UNAUTHORIZED_OVERDRAFT_DETECTED` |
| TC-022 | Backdated 3-day delta | BackdatedAdjustmentService: `+20.54794` |
| TC-023 | Idempotent replay | Duplicate key → zero new rows |
| TC-024 | EOD roll-forward / capitalization | ReconciliationService: `1000+100+20−1120=0` |
| TC-025 | Missing fixing fallback | MarketRateFallbackService: `PRIOR_FIXING_APPLIED`, `0.00100%` |
| TC-026 | Max cap enforcement | RateComposer: 6.25%→6.00%, `16.43835` |

## Additional red-green tests

- Configuration validation: tier gap (D08), overlap, floor > cap (FR-02).
- Precision: trunc14 toward zero for negative factors; round-half-up display for `134.24657 → 134.25`.
- REST: MockMvc contract for simulate, CRUD, idempotency 409, test runner 26/26.
- Frontend: Vitest for formatting/precision display and API mapping; Playwright smoke for 4 pages.
