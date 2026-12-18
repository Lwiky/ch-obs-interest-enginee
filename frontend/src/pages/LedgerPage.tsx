import { useEffect, useState } from 'react'
import { Chip, MenuItem, TextField } from '@mui/material'
import { Database, FileCheck2, ReceiptText } from 'lucide-react'
import PageShell from '../components/PageShell'
import PrecisionCard from '../components/PrecisionCard'
import { api, errorMessage } from '../api/client'
import type { Account, Accrual, Adjustment, Posting, Reconciliation } from '../api/types'
import { money, statusTone } from '../utils/format'

export default function LedgerPage() {
  const [accounts, setAccounts] = useState<Account[]>([])
  const [accountId, setAccountId] = useState('ACC-001')
  const [accruals, setAccruals] = useState<Accrual[]>([])
  const [adjustments, setAdjustments] = useState<Adjustment[]>([])
  const [postings, setPostings] = useState<Posting[]>([])
  const [proof, setProof] = useState<Reconciliation | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get<Account[]>('/api/accounts').then((r) => setAccounts(r.data)).catch((e) => console.error(errorMessage(e)))
  }, [])

  useEffect(() => {
    api.get<Accrual[]>(`/api/accruals?accountId=${accountId}`).then((r) => setAccruals(r.data)).catch((e) => setError(errorMessage(e)))
    api.get<Adjustment[]>(`/api/adjustments?accountId=${accountId}`).then((r) => setAdjustments(r.data)).catch((e) => setError(errorMessage(e)))
    api.get<Reconciliation>(`/api/accruals/reconciliation?accountId=${accountId}`).then((r) => setProof(r.data)).catch((e) => setError(errorMessage(e)))
    api.get<Posting[]>(`/api/postings?accountId=${accountId}`).then((r) => setPostings(r.data)).catch((e) => setError(errorMessage(e)))
  }, [accountId])

  return (
    <PageShell eyebrow="EOD controls" title="Daily Accrual Ledger"
      description="Inspect persisted daily accrual positions, immutable backdated adjustment journals, capitalization instructions and the roll-forward proof."
      actions={<TextField select size="small" label="Account" value={accountId} onChange={(e) => setAccountId(e.target.value)}
        sx={{ minWidth: 210, background: '#fff' }}>
        {accounts.map((a) => <MenuItem key={a.accountId} value={a.accountId}>{a.accountId} · {a.currency}</MenuItem>)}
      </TextField>}>
      {error && <div role="alert" className="mb-4 rounded-lg border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700">{error}</div>}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <PrecisionCard label="Opening accrual" value={proof?.opening ?? '0.00000'} />
        <PrecisionCard label="Daily accrual total" value={proof?.dailyTotal ?? '0.00000'} />
        <PrecisionCard label="Backdated adjustments" value={proof?.adjustmentTotal ?? '0.00000'} />
        <PrecisionCard accent label="Capitalized amount" value={proof?.capitalized ?? '0.00000'} hint="Immutable GL posting instruction" />
      </div>

      <div className="mt-5 grid gap-5 xl:grid-cols-[1.35fr_1fr]">
        <section className="card-surface overflow-hidden">
          <div className="flex items-center gap-2 border-b border-slate-200 px-4 py-3">
            <Database size={17} className="text-hsbc-red" />
            <h2 className="text-sm font-semibold text-hsbc-navy">Daily accrual positions</h2>
            <span className="ml-auto text-xs text-slate-500">{accruals.length} rows</span>
          </div>
          <div className="max-h-[520px] overflow-auto">
            <table className="w-full min-w-[720px]">
              <thead><tr>
                <th className="table-head">Date</th><th className="table-head text-right">Balance</th>
                <th className="table-head text-right">Rate</th><th className="table-head text-right">Factor (14dp)</th>
                <th className="table-head text-right">Accrual (5dp)</th><th className="table-head">Type</th>
              </tr></thead>
              <tbody>
                {accruals.map((a) => (
                  <tr key={a.accrualId} className="hover:bg-slate-50">
                    <td className="table-cell num text-xs">{a.accrualDate}</td>
                    <td className="table-cell num text-right text-xs">{money(a.dayEndBalance)}</td>
                    <td className="table-cell num text-right text-xs">{(Number(a.appliedRate) * 100).toFixed(5)}%</td>
                    <td className="table-cell num text-right text-xs">{a.dailyFactor}</td>
                    <td className="table-cell num text-right font-semibold">{money(a.accruedAmount)}</td>
                    <td className="table-cell"><span className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ring-1 ${statusTone(a.interestType)}`}>{a.interestType}</span></td>
                  </tr>
                ))}
                {accruals.length === 0 && <tr><td colSpan={6} className="table-cell text-center text-slate-500">No accruals yet. Run a simulation for {accountId} to create one.</td></tr>}
              </tbody>
            </table>
          </div>
        </section>

        <div className="space-y-5">
          <section className="card-surface p-4">
            <div className="flex items-center gap-2"><FileCheck2 size={17} className="text-hsbc-red" /><h2 className="text-sm font-semibold text-hsbc-navy">Roll-forward proof</h2></div>
            <div className="mt-3 space-y-2 rounded-lg bg-slate-50 p-3 text-xs text-slate-700">
              <p className="num">Opening + Daily + Adjustments − Capitalized = Closing</p>
              <p className="num font-semibold text-hsbc-navy">{proof?.opening ?? '0.00000'} + {proof?.dailyTotal ?? '0.00000'} + {proof?.adjustmentTotal ?? '0.00000'} − {proof?.capitalized ?? '0.00000'} = {proof?.closing ?? '0.00000'}</p>
            </div>
            <div className="mt-3 flex items-center gap-2">
              <Chip size="small" label={proof?.status ?? 'REVIEW'} sx={{ background: proof?.status === 'BALANCED' ? '#e8f5e9' : '#fff3e0', fontWeight: 700 }} />
              <span className="text-xs text-slate-500">Tolerance 0.00001</span>
            </div>
          </section>

          <section className="card-surface overflow-hidden">
            <div className="flex items-center gap-2 border-b border-slate-200 px-4 py-3"><ReceiptText size={17} className="text-hsbc-red" /><h2 className="text-sm font-semibold text-hsbc-navy">Adjustment journals</h2></div>
            <table className="w-full"><thead><tr><th className="table-head">Value date</th><th className="table-head text-right">Delta</th><th className="table-head">Reason</th></tr></thead>
              <tbody>{adjustments.map((a) => (
                <tr key={a.adjustmentId}><td className="table-cell num text-xs">{a.valueDate}</td><td className="table-cell num text-right text-xs">{money(a.deltaAmount)}</td><td className="table-cell text-xs">{a.reasonCode}</td></tr>
              ))}</tbody></table>
          </section>

          <section className="card-surface overflow-hidden">
            <div className="border-b border-slate-200 px-4 py-3 text-sm font-semibold text-hsbc-navy">Posting instructions</div>
            <table className="w-full"><thead><tr><th className="table-head">Period</th><th className="table-head text-right">Amount</th><th className="table-head">Type</th></tr></thead>
              <tbody>{postings.map((p) => (
                <tr key={p.instructionId}><td className="table-cell num text-xs">{p.periodStart} → {p.periodEnd}</td><td className="table-cell num text-right text-xs">{money(p.totalInterest)}</td><td className="table-cell text-xs">{p.postingType}</td></tr>
              ))}</tbody></table>
          </section>
        </div>
      </div>
    </PageShell>
  )
}
