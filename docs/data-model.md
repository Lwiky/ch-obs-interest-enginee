# Relational Data Model (SDD)

Mirrors FRD §4.1 exactly. H2 file database for dev (`./data/obs-interest`), in-memory for tests. All rates/amounts use `BigDecimal` with the specified scale; immutability of historical records is enforced by service logic (no in-place updates to accrual/adjustment/posting rows).

| Table | PK | Columns | Invariants |
| --- | --- | --- | --- |
| `ACCOUNT_INTEREST_PROFILE` | `ACCOUNT_ID` | `CURRENCY CHAR(3)`, `PRODUCT_CODE`, `CUSTOMER_GROUP`, `STAFF_IND`, `NCI_EXEMPT_IND`, `SCHEME_OVERRIDE_ID`, `OVERRIDE_FROM_DATE`, `OVERRIDE_TO_DATE` | override dates ordered; staff funds excluded from TRB bonus |
| `INTEREST_SCHEME_DEF` | `SCHEME_ID`, `VERSION_NO` | `SCHEME_NAME`, `CALC_MODE` (SIMPLE/COMPOUND), `TIER_METHOD` (STRAIGHT/MULTI_STEP), `DAY_OPTION` (A/B/C/E), `BASE_RATE_CODE`, `EFFECTIVE_FROM`, `EFFECTIVE_TO`, margin fields, `MIN_RATE`, `MAX_RATE` | `MIN_RATE <= MAX_RATE` |
| `INTEREST_TIER_MATRIX` | `TIER_ID` | `SCHEME_ID`, `TRB_LOWER`, `TRB_UPPER`, `BAL_LOWER`, `BAL_UPPER`, `BASE_SPREAD`, `PCT_VARIANCE`, `MIN_RATE`, `MAX_RATE`, `RATE_OVERRIDE_CODE` | ≤10 TRB × ≤10 balance bands; closed cent intervals; no gaps/overlaps |
| `MARKET_RATE_FIXING` | `RATE_CODE`, `FIXING_DATE` | `TENOR`, `BID_RATE`, `OFFER_RATE`, `APPLIED_RATE`, `STATUS`, `FALLBACK_RATE_CODE` | fallback only when configured |
| `DAILY_ACCRUAL_LEDGER` | `ACCRUAL_ID` | `ACCOUNT_ID`, `ACCRUAL_DATE`, `DAY_END_BALANCE`, `APPLIED_RATE`, `DAILY_FACTOR NUMERIC(18,14)`, `ACCRUED_AMOUNT NUMERIC(18,5)`, `INTEREST_TYPE` (CREDIT/NCI), `STATUS` | one row/day/account/type; 5-decimal storage |
| `INTEREST_ADJUSTMENT_LOG` | `ADJUSTMENT_ID` | `ACCOUNT_ID`, `VALUE_DATE`, `POSTING_DATE`, `ORIGINAL_ACCRUAL`, `REVISED_ACCRUAL`, `DELTA_AMOUNT`, `IDEMPOTENCY_KEY UNIQUE`, `REASON_CODE` | append-only |
| `INTEREST_POSTING_INSTRUCTION` | `INSTRUCTION_ID` | `ACCOUNT_ID`, `PERIOD_START`, `PERIOD_END`, `TOTAL_INTEREST NUMERIC(18,2)`, `POSTING_TYPE` (CAPITALIZE/NCI_CHARGE), `IDEMPOTENCY_KEY UNIQUE`, `STATUS` | append-only; deterministic key |

## Reconciliation identity (FR-10)

`OpeningAccrual + ΣDailyAccrual + ΣAdjustments − CapitalizedAmount = ClosingAccrual`, tolerance `0.00001`; violations raise `RECONCILIATION_BREAK`.

## Seed strategy

`DataSeeder` loads fixtures for TC-001~TC-026: scheme `SCH-HKD-STD-01` with tiers 0–99,999.99 @4%, 100,000–299,999.99 @5%, 300,000–499,999.99 @7%, 500,000+ @9%; CNY ESSA quadrants; staff plan; AUD/USD plans; market fixings (BRHKD0, HIBOR, USDTD2, USDTDR, CNYTDR, ONAUBD, AUDTD2); accounts and override windows. Test fixtures use the same seed to ensure the UI runner and JUnit assertions share one source of truth.
