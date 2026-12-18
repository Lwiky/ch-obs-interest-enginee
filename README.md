# HSBC OBS Credit Interest System

A deterministic credit-interest web system built from `OBS_Credit_Interest_Functional_Spec_and_Test_Cases.docx` (FRD `OBS-ENG-FRD-TEST-2026-V1.0`). React + TypeScript frontend, Spring Boot 3 REST microservice, H2 database, SDD docs first and red-green TDD driven by the FRD's 26 golden test cases.

## Run locally

```bash
# Terminal 1 — API (http://localhost:8082, H2 console at /h2-console)
cd backend && mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8082

# Terminal 2 — UI (http://localhost:5174)
cd frontend && npm install && VITE_API_BASE_URL=http://localhost:8082 npm run dev -- --port 5174
```

Ports 8082 and 5174 are used because port 8080 is occupied by another process. Both are configurable via `--server.port`, `VITE_API_BASE_URL` and Vite's `--port` flag.

## Verify

```bash
cd backend && mvn test          # 32 tests: 21 engine TCs + 7 ops TCs + 4 API integration tests
cd frontend && npm test         # Vitest unit tests
cd frontend && npm run build    # TypeScript + production bundle
```

## End-to-end scripts

The browser E2E harness is under `e2e/`:

- `e2e/e2e-run.js` — main 26-case browser flow and screenshot capture
- `e2e/e2e-rerun.js` — reseed and rerun verification
- `e2e/build_report.py` — builds the Excel evidence workbook from `e2e/results/e2e-results.json`

The scripts default to the local services (`http://localhost:5174/` and `http://localhost:8082/api`) and can be pointed elsewhere with:

```bash
E2E_UI_BASE=http://localhost:5174/
E2E_API_BASE=http://localhost:8082/api
E2E_SHOT_DIR=docs/verification/e2e-screenshots
```

Generated E2E results, screenshots and reports are local outputs and are ignored by Git. The source Excel oracle lives at `test-data/OBS_Credit_Interest_Calculation_26_Test_Case_Evidences.xlsx`.

The UI **Golden Test Runner** page calls `GET /api/testcases/run` and reports 26/26 PASS against the live API. Browser smoke-test screenshots for all four pages are in `docs/verification/`. An auditable Excel evidence workbook generated from a live API run is available as `OBS_Credit_Interest_Test_Evidence_26_Scenarios.xlsx` in the project root.

## What is implemented

- **FR-01** scheme precedence with account override expiry and staff salary isolation
- **FR-02** four-layer rate composition with floor/cap clamping and fixing fallback
- **FR-03** two-dimensional TRB × balance tier matrix (10 × 10 maximum, closed cent intervals, gap/overlap rejection)
- **FR-04/05** Straight and Multi-Step tiering, Simple and Daily Compound interest, opening accrual allocated to the highest tier slice
- **FR-06** day options A (30/360), B (Actual/360), C (Actual/365 or 366), E (Actual/365 fixed), weekend and mid-interval rate-change splitting
- **FR-07** BigDecimal-only arithmetic with `trunc14`, `trunc5` and round-half-up to 2dp; factors/raw amounts serialized as strings
- **FR-08** NCI on positive balances only, exemption flag, zero-floor clamping, strict non-netting, negative balances routed to the overdraft boundary with HTTP 422
- **FR-09/10** backdated delta journals with unique idempotency keys, capitalization posting instructions, roll-forward reconciliation
- **FR-11** tamper-evident style append-only journals; this demo does not benchmark the 10M-account EOD target

## Layout

- `docs/` — SDD artifacts: architecture, API contract, data model, 26-case traceability test plan
- `backend/src/main/java/com/hsbc/obs/interest/engine/` — pure deterministic calculation engine
- `backend/src/main/java/com/hsbc/obs/interest/ops/` — backdated, capitalization, reconciliation, fallback services
- `backend/src/main/java/com/hsbc/obs/interest/api/` — REST controllers, DTOs, golden scenario runner
- `backend/src/main/java/com/hsbc/obs/interest/config/DataSeeder.java` — golden scenario and product fixture data
- `frontend/src/pages/` — Simulator, Scheme Admin, Accrual Ledger, Golden Test Runner

## TDD workflow used

For each module: write a failing JUnit/Vitest case with an exact FRD oracle → implement until green → refactor. The engine tests encode stored amounts such as `172.60273`, `134.64064`, `38.35616` and `-1.36986`, while the API test runner replays the same fixtures through the REST layer.
