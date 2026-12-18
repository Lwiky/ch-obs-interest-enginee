import { useEffect, useState } from 'react'
import { Button, Chip, CircularProgress, MenuItem, TextField } from '@mui/material'
import { Calculator, ChevronRight, ShieldCheck } from 'lucide-react'
import PageShell from '../components/PageShell'
import PrecisionCard from '../components/PrecisionCard'
import TierBreakdownTable from '../components/TierBreakdownTable'
import { api, errorMessage } from '../api/client'
import type { Account, SimulationRequest, SimulationResponse } from '../api/types'
import { money, percent, statusTone } from '../utils/format'

const initial: SimulationRequest = {
  accountId: 'ACC-001',
  currency: 'HKD',
  calculationDate: '2001-02-03',
  nextProcessingDate: '2001-02-05',
  dayEndLedgerBalance: 450000,
  totalRelationshipBalance: 450000,
  openingAccruedInterest: 1000,
  isStaff: false,
  nciExemption: false,
}

export default function SimulatorPage() {
  const [form, setForm] = useState<SimulationRequest>(initial)
  const [accounts, setAccounts] = useState<Account[]>([])
  const [result, setResult] = useState<SimulationResponse | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    api.get<Account[]>('/api/accounts').then((r) => setAccounts(r.data)).catch((e) => console.error(errorMessage(e)))
  }, [])

  const update = (key: keyof SimulationRequest, value: string | number | boolean) => {
    setForm((current) => ({ ...current, [key]: value }))
  }

  const selectAccount = (id: string) => {
    const account = accounts.find((a) => a.accountId === id)
    if (!account) return
    setForm((current) => ({
      ...current,
      accountId: id,
      currency: account.currency,
      dayEndLedgerBalance: Number(account.dayEndLedgerBalance),
      totalRelationshipBalance: Number(account.totalRelationshipBalance),
      isStaff: account.staffInd === 'Y',
      nciExemption: account.nciExemptInd === 'Y',
    }))
  }

  const run = () => {
    setLoading(true)
    setError('')
    api.post<SimulationResponse>('/api/calculations/simulate', form)
      .then((r) => { setResult(r.data); setLoading(false) })
      .catch((e) => { setError(errorMessage(e)); setResult(null); setLoading(false) })
  }

  return (
    <PageShell
      eyebrow="Real-time calculation"
      title="Interest Calculation Simulator"
      description="Replay the deterministic 7-stage OBS pipeline: scheme precedence, four-layer pricing, tier slicing, day-count factors and EOD reconciliation."
      actions={<Chip icon={<ShieldCheck size={14} />} label="BigDecimal precision contract" sx={{ background: '#eef2f7', color: '#0A1E3C', fontWeight: 600 }} />}
    >
      <div className="grid gap-5 xl:grid-cols-[370px_1fr]">
        <section className="card-surface h-fit p-5">
          <div className="mb-4 flex items-center gap-2">
            <span className="grid h-8 w-8 place-items-center rounded-lg bg-hsbc-red/10 text-hsbc-red"><Calculator size={17} /></span>
            <div>
              <h2 className="text-sm font-semibold text-hsbc-navy">Calculation input</h2>
              <p className="text-xs text-slate-500">FRD §4.2 contract payload</p>
            </div>
          </div>
          <div className="space-y-3">
            <TextField select fullWidth size="small" label="Account" value={form.accountId}
              onChange={(e) => selectAccount(e.target.value)}>
              {accounts.map((a) => <MenuItem key={a.accountId} value={a.accountId}>{a.accountId} · {a.currency}</MenuItem>)}
            </TextField>
            <div className="grid grid-cols-2 gap-3">
              <TextField size="small" label="Currency" value={form.currency} onChange={(e) => update('currency', e.target.value)} />
              <TextField size="small" type="number" label="Opening accrued" value={form.openingAccruedInterest}
                onChange={(e) => update('openingAccruedInterest', Number(e.target.value))} />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <TextField size="small" type="date" label="Processing date" slotProps={{ inputLabel: { shrink: true } }}
                value={form.calculationDate} onChange={(e) => update('calculationDate', e.target.value)} />
              <TextField size="small" type="date" label="Next processing date" slotProps={{ inputLabel: { shrink: true } }}
                value={form.nextProcessingDate} onChange={(e) => update('nextProcessingDate', e.target.value)} />
            </div>
            <TextField fullWidth size="small" type="number" label="Day-end ledger balance"
              value={form.dayEndLedgerBalance} onChange={(e) => update('dayEndLedgerBalance', Number(e.target.value))} />
            <TextField fullWidth size="small" type="number" label="Total relationship balance"
              value={form.totalRelationshipBalance} onChange={(e) => update('totalRelationshipBalance', Number(e.target.value))} />
            <label className="flex cursor-pointer items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={form.isStaff} onChange={(e) => update('isStaff', e.target.checked)}
                className="h-4 w-4 accent-[#DB0011]" /> Staff salary preferential plan
            </label>
            <label className="flex cursor-pointer items-center gap-2 text-sm text-slate-600">
              <input type="checkbox" checked={form.nciExemption} onChange={(e) => update('nciExemption', e.target.checked)}
                className="h-4 w-4 accent-[#DB0011]" /> NCI exemption flag active
            </label>
            <Button variant="contained" fullWidth onClick={run} disabled={loading}
              endIcon={loading ? <CircularProgress size={16} color="inherit" /> : <ChevronRight size={16} />}
              sx={{ background: '#DB0011', '&:hover': { background: '#A5000C' }, py: 1.1, fontWeight: 700 }}>
              Calculate interest
            </Button>
            {error && <div role="alert" className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">{error}</div>}
          </div>
        </section>

        <section className="space-y-4">
          {result ? (
            <>
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                <PrecisionCard accent label="Stored accrual (5dp)" value={money(result.dailyAccrualStored, result.accountId.includes('USD') ? 'USD ' : '')}
                  hint={`Elapsed days: ${result.elapsedDays} · Method ${result.dayCountMethod}`} />
                <PrecisionCard label="Display / payout (2dp)" value={money(result.displayAmount)}
                  hint={result.interestType === 'NCI' ? `Customer charge ${money(result.customerCharge)}` : 'Round half-up to currency cents'} />
                <PrecisionCard label="Daily rate factor (14dp)" value={result.dailyRateFactor} hint={`Applied rate ${percent(result.appliedRate)}`} />
                <PrecisionCard label="Raw calculated amount" value={result.rawCalculatedAmount} hint={`${result.appliedRateStatus} · ${result.reconciliationStatus}`} />
              </div>
              <div className="card-surface flex flex-wrap items-center gap-3 px-4 py-3">
                <span className="label">Resolved scheme</span>
                <span className="num text-sm font-semibold text-hsbc-navy">{result.resolvedSchemeId}</span>
                <span className={`rounded-full px-2 py-1 text-[11px] font-semibold ring-1 ${statusTone(result.interestType)}`}>{result.interestType}</span>
                <span className="ml-auto text-xs text-slate-500">Tier {result.locatedTier.tierIndex} · {result.calcMode} · {result.tierMethod} · /{result.daysInYear}</span>
              </div>
              <TierBreakdownTable slices={result.tierSlices} currency={result.accountId.includes('USD') ? 'USD ' : ''} />
            </>
          ) : (
            <div className="card-surface flex min-h-[420px] flex-col items-center justify-center gap-3 p-10 text-center">
              <span className="grid h-14 w-14 place-items-center rounded-2xl bg-hsbc-red/10 text-hsbc-red"><Calculator size={26} /></span>
              <h2 className="text-lg font-semibold text-hsbc-navy">Ready for deterministic accrual</h2>
              <p className="max-w-md text-sm text-slate-500">Select a seeded account and run the calculation. The result exposes the exact tier band, 14-decimal factor, 5-decimal stored amount and rounded payout required by the FRD.</p>
            </div>
          )}
        </section>
      </div>
    </PageShell>
  )
}
