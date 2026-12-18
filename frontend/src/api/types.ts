export interface SimulationRequest {
  accountId: string
  currency: string
  calculationDate: string
  nextProcessingDate: string
  dayEndLedgerBalance: number
  totalRelationshipBalance: number
  openingAccruedInterest: number
  isStaff: boolean
  nciExemption: boolean
}

export interface TierResult {
  tierIndex: number
  lower: number
  upper: number
  rate: number
}

export interface TierSlice {
  tierIndex: number
  lower: number
  upper: number
  amount: number
  factor: string
}

export interface SimulationResponse {
  accountId: string
  calculationDate: string
  resolvedSchemeId: string
  dayCountMethod: string
  daysInYear: number
  elapsedDays: number
  tierMethod: string
  calcMode: string
  locatedTier: TierResult
  tierSlices: TierSlice[]
  appliedRate: string
  dailyRateFactor: string
  rawCalculatedAmount: string
  dailyAccrualStored: number
  displayAmount: number
  customerCharge: number
  interestType: string
  reconciliationStatus: string
  appliedRateStatus: string
}

export interface Account {
  accountId: string
  currency: string
  productCode: string
  customerGroup: string
  staffInd: string
  nciExemptInd: string
  schemeOverrideId: string
  overrideFromDate: string | null
  overrideToDate: string | null
  dayEndLedgerBalance: number
  totalRelationshipBalance: number
}

export interface Scheme {
  schemeId: string
  versionNo: number
  schemeName: string
  calcMode: string
  tierMethod: string
  dayOption: string
  baseRateCode: string
  minRate: number
  maxRate: number
}

export interface TierRow {
  tierId: number
  schemeId: string
  tierIndex: number
  trbLower: number
  trbUpper: number
  balLower: number
  balUpper: number
  baseRate: number | null
  baseSpread: number
  pctVariance: number
  bonusSpread: number
  minRate: number
  maxRate: number
  rateOverrideCode: string | null
}

export interface Fixing {
  rateCode: string
  fixingDate: string
  tenor: string
  appliedRate: number
  status: string
  fallbackRateCode: string | null
}

export interface Accrual {
  accrualId: number
  accountId: string
  accrualDate: string
  dayEndBalance: number
  appliedRate: number
  dailyFactor: string
  accruedAmount: number
  interestType: string
  status: string
}

export interface Adjustment {
  adjustmentId: number
  accountId: string
  valueDate: string
  postingDate: string
  deltaAmount: number
  idempotencyKey: string
  reasonCode: string
}

export interface Posting {
  instructionId: number
  accountId: string
  periodStart: string
  periodEnd: string
  totalInterest: number
  postingType: string
  idempotencyKey: string
  status: string
}

export interface Reconciliation {
  accountId: string
  date: string
  opening: string
  dailyTotal: string
  adjustmentTotal: string
  capitalized: string
  closing: string
  status: string
}

export interface Scenario {
  id: string
  name: string
  category: string
  expected: string
}

export interface ScenarioResult extends Scenario {
  actual: string
  passed: boolean
  detail: string
}

export interface TestRun {
  total: number
  passed: number
  results: ScenarioResult[]
}
