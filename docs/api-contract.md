# REST API Contract (SDD)

Base URL: `http://localhost:8080`. All monetary strings preserve exact decimals; dates use ISO `yyyy-MM-dd`.

## `POST /api/calculations/simulate`

Request (FRD §4.2):

```json
{
  "accountId": "ACC-HKD-8829102",
  "currency": "HKD",
  "calculationDate": "2026-12-04",
  "nextProcessingDate": "2026-12-05",
  "dayEndLedgerBalance": 450000.00,
  "totalRelationshipBalance": 1250000.00,
  "openingAccruedInterest": 1000.00000,
  "isStaff": false,
  "nciExemption": false
}
```

Response:

```json
{
  "accountId": "ACC-HKD-8829102",
  "calculationDate": "2026-12-04",
  "resolvedSchemeId": "SCH-HKD-STD-01",
  "dayCountMethod": "C",
  "daysInYear": 365,
  "elapsedDays": 1,
  "tierMethod": "STRAIGHT",
  "calcMode": "SIMPLE",
  "locatedTier": { "tierIndex": 3, "lower": 300000.00, "upper": 499999.99, "rate": 0.070000 },
  "tierSlices": [],
  "dailyRateFactor": "0.00019178082191",
  "rawCalculatedAmount": "86.301369859500",
  "dailyAccrualStored": 86.30137,
  "displayAmount": 86.30,
  "interestType": "CREDIT",
  "reconciliationStatus": "BALANCED"
}
```

`interestType` is `CREDIT`, `NCI`, `ZERO`, or `EXEMPTED`; `dailyRateFactor`/`rawCalculatedAmount` are strings. A negative balance returns HTTP 422 with code `UNAUTHORIZED_OVERDRAFT_DETECTED` and no accrual.

## Resource endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/accounts` | Account interest profiles |
| PUT | `/api/accounts/{id}` | Update profile (override dates, staff/NCI flags) |
| GET | `/api/schemes` | Scheme definitions (versioned) |
| POST | `/api/schemes` | Create scheme; rejects floor > cap |
| GET | `/api/schemes/{id}/tiers` | 2D tier matrix cells |
| PUT | `/api/schemes/{id}/tiers` | Replace matrix; rejects gaps/overlaps |
| GET | `/api/fixings` | Market rate fixings |
| PUT | `/api/fixings/{code}/{date}` | Upsert fixing |
| GET | `/api/accruals?accountId=` | Daily accrual ledger |
| GET | `/api/accruals/reconciliation?accountId=&date=` | Roll-forward proof |
| POST | `/api/adjustments/backdated` | Replay + delta journal (idempotency key required) |
| POST | `/api/postings/capitalize` | Capitalization instruction (idempotent) |
| GET | `/api/postings` | Posting instructions |
| GET | `/api/testcases` | 26 golden scenario metadata |
| GET | `/api/testcases/run` | Execute all scenarios; per-case PASS/FAIL with expected vs actual |

## Error model

```json
{ "code": "TIER_GAP_DETECTED", "message": "...", "traceId": "..." }
```

Codes: `UNAUTHORIZED_OVERDRAFT_DETECTED`, `MISSING_RATE_FIXING`, `TIER_GAP_DETECTED`, `TIER_OVERLAP_DETECTED`, `INVALID_RATE_BOUNDS`, `INVALID_DATE_RANGE`, `DUPLICATE_IDEMPOTENCY_KEY`, `RECONCILIATION_BREAK`. Mapped to 400 (configuration/input), 409 (duplicate key), 422 (domain boundary), 500 (unexpected).

## CORS

Allowed origins: `http://localhost:5173`, `http://127.0.0.1:5173`. Methods: GET/POST/PUT/DELETE/OPTIONS.
