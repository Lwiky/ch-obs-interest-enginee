import { useEffect, useState } from 'react'
import { Button, MenuItem, TextField } from '@mui/material'
import { Save, Settings2 } from 'lucide-react'
import PageShell from '../components/PageShell'
import { api, errorMessage } from '../api/client'
import type { Account, Fixing, Scheme, TierRow } from '../api/types'
import { money, percent } from '../utils/format'

export default function AdminPage() {
  const [accounts, setAccounts] = useState<Account[]>([])
  const [schemes, setSchemes] = useState<Scheme[]>([])
  const [tiers, setTiers] = useState<TierRow[]>([])
  const [fixings, setFixings] = useState<Fixing[]>([])
  const [schemeId, setSchemeId] = useState('SCH-HKD-STD-01')
  const [notice, setNotice] = useState('')
  const [fixing, setFixing] = useState({ rateCode: 'USDTD2', fixingDate: '2026-12-04', appliedRate: '0.000819', fallbackRateCode: 'USDTDR' })

  const load = () => {
    api.get<Account[]>('/api/accounts').then((r) => setAccounts(r.data)).catch((e) => console.error(errorMessage(e)))
    api.get<Scheme[]>('/api/schemes').then((r) => setSchemes(r.data)).catch((e) => console.error(errorMessage(e)))
    api.get<Fixing[]>('/api/fixings').then((r) => setFixings(r.data)).catch((e) => console.error(errorMessage(e)))
  }

  useEffect(load, [])

  useEffect(() => {
    api.get<TierRow[]>(`/api/schemes/${schemeId}/tiers`).then((r) => setTiers(r.data)).catch((e) => console.error(errorMessage(e)))
  }, [schemeId])

  const editTier = (index: number, key: keyof TierRow, value: string) => {
    setTiers((rows) => rows.map((row, i) => i === index ? { ...row, [key]: Number(value) } : row))
  }

  const saveTiers = () => {
    api.put<TierRow[]>(`/api/schemes/${schemeId}/tiers`, tiers)
      .then((r) => { setTiers(r.data); setNotice('Tier matrix saved. Gap, overlap and bounds validation passed.') })
      .catch((e) => setNotice(errorMessage(e)))
  }

  const saveFixing = () => {
    api.put(`/api/fixings/${fixing.rateCode}/${fixing.fixingDate}`, fixing)
      .then(load)
      .then(() => setNotice('Fixing updated.'))
      .catch((e) => setNotice(errorMessage(e)))
  }

  return (
    <PageShell eyebrow="Configuration control" title="Scheme & Tier Matrix Admin"
      description="Maintain versioned scheme definitions, the two-dimensional TRB × balance tier matrix, account overrides and market fixing fallbacks. Invalid configurations are rejected before deployment.">
      {notice && <div role="status" className="mb-4 rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-2 text-sm text-emerald-700">{notice}</div>}
      <div className="grid gap-5 xl:grid-cols-[1fr_340px]">
        <div className="space-y-5">
          <section className="card-surface overflow-hidden">
            <div className="flex flex-wrap items-center gap-3 border-b border-slate-200 px-4 py-3">
              <Settings2 size={17} className="text-hsbc-red" />
              <h2 className="text-sm font-semibold text-hsbc-navy">Interest schemes</h2>
              <span className="text-xs text-slate-500">{schemes.length} versioned plans</span>
            </div>
            <div className="grid gap-3 p-4 md:grid-cols-3">
              {schemes.map((s) => (
                <button key={s.schemeId} onClick={() => setSchemeId(s.schemeId)}
                  className={`cursor-pointer rounded-lg border p-3 text-left transition ${s.schemeId === schemeId ? 'border-hsbc-red bg-red-50/60 ring-1 ring-hsbc-red/30' : 'border-slate-200 hover:border-slate-400'}`}>
                  <p className="num text-xs font-semibold text-hsbc-navy">{s.schemeId}</p>
                  <p className="mt-1 text-xs text-slate-500">{s.schemeName}</p>
                  <p className="mt-2 text-[11px] text-slate-500">{s.calcMode} · {s.tierMethod} · Method {s.dayOption}</p>
                </button>
              ))}
            </div>
          </section>

          <section className="card-surface overflow-hidden">
            <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
              <div>
                <h2 className="text-sm font-semibold text-hsbc-navy">Tier matrix · {schemeId}</h2>
                <p className="text-xs text-slate-500">Closed cent intervals; up to 10 × 10 cells; no gaps or overlaps.</p>
              </div>
              <Button size="small" variant="contained" startIcon={<Save size={15} />} onClick={saveTiers}
                sx={{ background: '#DB0011', '&:hover': { background: '#A5000C' } }}>Save matrix</Button>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full min-w-[860px]">
                <thead><tr>
                  <th className="table-head">#</th><th className="table-head">TRB band</th><th className="table-head">Balance band</th>
                  <th className="table-head">Base rate</th><th className="table-head">Spread</th><th className="table-head">Variance</th>
                  <th className="table-head">Bonus</th><th className="table-head">Floor / cap</th><th className="table-head">Override</th>
                </tr></thead>
                <tbody>
                  {tiers.map((tier, i) => (
                    <tr key={tier.tierId ?? i} className="hover:bg-slate-50">
                      <td className="table-cell font-semibold">T{tier.tierIndex}</td>
                      <td className="table-cell num text-xs">{money(tier.trbLower)} – {money(tier.trbUpper)}</td>
                      <td className="table-cell num text-xs">{money(tier.balLower)} – {money(tier.balUpper)}</td>
                      <td className="table-cell"><input className="field num w-24 py-1" type="number" step="0.00001"
                        value={tier.baseRate ?? 0} onChange={(e) => editTier(i, 'baseRate', e.target.value)} /></td>
                      <td className="table-cell"><input className="field num w-24 py-1" type="number" step="0.00001"
                        value={tier.baseSpread} onChange={(e) => editTier(i, 'baseSpread', e.target.value)} /></td>
                      <td className="table-cell"><input className="field num w-20 py-1" type="number" step="0.01"
                        value={tier.pctVariance} onChange={(e) => editTier(i, 'pctVariance', e.target.value)} /></td>
                      <td className="table-cell"><input className="field num w-20 py-1" type="number" step="0.00001"
                        value={tier.bonusSpread} onChange={(e) => editTier(i, 'bonusSpread', e.target.value)} /></td>
                      <td className="table-cell num text-xs">{percent(tier.minRate)} / {percent(tier.maxRate)}</td>
                      <td className="table-cell num text-xs">{tier.rateOverrideCode ?? '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </div>

        <div className="space-y-5">
          <section className="card-surface p-4">
            <h2 className="text-sm font-semibold text-hsbc-navy">Market fixing</h2>
            <p className="mb-3 text-xs text-slate-500">Override a benchmark fixing or configure its authorised fallback.</p>
            <div className="space-y-3">
              <TextField fullWidth size="small" label="Rate code" value={fixing.rateCode}
                onChange={(e) => setFixing({ ...fixing, rateCode: e.target.value })} />
              <TextField fullWidth size="small" type="date" label="Fixing date" slotProps={{ inputLabel: { shrink: true } }}
                value={fixing.fixingDate} onChange={(e) => setFixing({ ...fixing, fixingDate: e.target.value })} />
              <TextField fullWidth size="small" type="number" label="Applied rate" value={fixing.appliedRate}
                onChange={(e) => setFixing({ ...fixing, appliedRate: e.target.value })} />
              <TextField fullWidth size="small" label="Fallback code" value={fixing.fallbackRateCode}
                onChange={(e) => setFixing({ ...fixing, fallbackRateCode: e.target.value })} />
              <Button variant="outlined" fullWidth onClick={saveFixing} sx={{ borderColor: '#DB0011', color: '#DB0011' }}>Update fixing</Button>
            </div>
          </section>

          <section className="card-surface overflow-hidden">
            <h2 className="border-b border-slate-200 px-4 py-3 text-sm font-semibold text-hsbc-navy">Account profiles</h2>
            <div className="max-h-64 overflow-y-auto">
              <table className="w-full">
                <thead><tr><th className="table-head">Account</th><th className="table-head">Scheme</th><th className="table-head">Flags</th></tr></thead>
                <tbody>
                  {accounts.map((a) => (
                    <tr key={a.accountId} className="hover:bg-slate-50">
                      <td className="table-cell num text-xs">{a.accountId}</td>
                      <td className="table-cell text-xs">{a.schemeOverrideId}</td>
                      <td className="table-cell text-xs">{a.staffInd === 'Y' ? 'STAFF' : '—'} {a.nciExemptInd === 'Y' ? 'NCI-EXEMPT' : ''}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          <section className="card-surface overflow-hidden">
            <h2 className="border-b border-slate-200 px-4 py-3 text-sm font-semibold text-hsbc-navy">Recent fixings</h2>
            <div className="max-h-64 overflow-y-auto">
              <table className="w-full">
                <thead><tr><th className="table-head">Code</th><th className="table-head">Rate</th><th className="table-head">Fallback</th></tr></thead>
                <tbody>
                  {fixings.slice(-40).map((f, i) => (
                    <tr key={`${f.rateCode}-${i}`} className="hover:bg-slate-50">
                      <td className="table-cell num text-xs">{f.rateCode}</td>
                      <td className="table-cell num text-xs">{percent(f.appliedRate)}</td>
                      <td className="table-cell text-xs">{f.fallbackRateCode ?? '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </div>
      </div>
    </PageShell>
  )
}
