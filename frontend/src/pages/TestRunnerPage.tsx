import { useState } from 'react'
import { Button, Chip, LinearProgress } from '@mui/material'
import { Cell, Pie, PieChart, ResponsiveContainer } from 'recharts'
import { FlaskConical, RefreshCw } from 'lucide-react'
import PageShell from '../components/PageShell'
import PrecisionCard from '../components/PrecisionCard'
import { api, errorMessage } from '../api/client'
import type { TestRun } from '../api/types'
import { categoryName } from '../utils/format'

const categories = ['ALL', 'A', 'B', 'C', 'D', 'E']

export default function TestRunnerPage() {
  const [run, setRun] = useState<TestRun | null>(null)
  const [filter, setFilter] = useState('ALL')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const runAll = () => {
    setLoading(true)
    setError('')
    api.get<TestRun>('/api/testcases/run')
      .then((r) => { setRun(r.data); setLoading(false) })
      .catch((e) => { setError(errorMessage(e)); setLoading(false) })
  }

  const results = (run?.results ?? []).filter((r) => filter === 'ALL' || r.category === filter)
  const chartData = [
    { name: 'PASS', value: run?.passed ?? 0, color: '#2E7D32' },
    { name: 'FAIL', value: (run?.total ?? 0) - (run?.passed ?? 0), color: '#DB0011' },
  ]

  return (
    <PageShell eyebrow="Acceptance oracles" title="Golden Scenario Test Runner"
      description="Replay all 26 FRD test cases against the live calculation API. Every stored amount, factor and rate is compared with the authoritative expected value."
      actions={<Button variant="contained" startIcon={loading ? <RefreshCw size={16} className="animate-spin" /> : <FlaskConical size={16} />}
        onClick={runAll} disabled={loading} sx={{ background: '#DB0011', '&:hover': { background: '#A5000C' }, fontWeight: 700 }}>
        {run ? 'Re-run 26 scenarios' : 'Run 26 scenarios'}
      </Button>}>
      {error && <div role="alert" className="mb-4 rounded-lg border border-rose-200 bg-rose-50 px-4 py-2 text-sm text-rose-700">{error}</div>}
      {loading && <div className="mb-4"><LinearProgress sx={{ '& .MuiLinearProgress-bar': { background: '#DB0011' } }} /></div>}
      {run && (
        <>
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <PrecisionCard accent label="Scenarios executed" value={String(run.total)} hint="TC-001 through TC-026" />
            <PrecisionCard label="Passed" value={String(run.passed)} hint="Exact oracle comparison" />
            <PrecisionCard label="Failed" value={String(run.total - run.passed)} hint="Zero tolerance for drift" />
            <div className="card-surface flex items-center gap-3 p-3">
              <div className="h-24 w-24">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart><Pie data={chartData} dataKey="value" innerRadius={28} outerRadius={42} stroke="none">
                    {chartData.map((entry) => <Cell key={entry.name} fill={entry.color} />)}
                  </Pie></PieChart>
                </ResponsiveContainer>
              </div>
              <div>
                <p className="label">Conformance</p>
                <p className="mt-1 text-xl font-semibold text-hsbc-navy">{Math.round((run.passed / run.total) * 100)}%</p>
              </div>
            </div>
          </div>

          <section className="card-surface mt-5 overflow-hidden">
            <div className="flex flex-wrap items-center gap-2 border-b border-slate-200 px-4 py-3">
              <h2 className="mr-auto text-sm font-semibold text-hsbc-navy">Scenario results</h2>
              {categories.map((c) => (
                <button key={c} onClick={() => setFilter(c)}
                  className={`cursor-pointer rounded-full border px-3 py-1 text-xs font-medium transition ${filter === c ? 'border-hsbc-red bg-hsbc-red text-white' : 'border-slate-300 bg-white text-slate-600 hover:border-hsbc-red'}`}>
                  {c === 'ALL' ? 'All' : `${c} · ${categoryName(c)}`}
                </button>
              ))}
            </div>
            <div className="overflow-x-auto">
              <table className="w-full min-w-[900px]">
                <thead><tr>
                  <th className="table-head">ID</th><th className="table-head">Scenario</th><th className="table-head">Category</th>
                  <th className="table-head">Expected</th><th className="table-head">Actual</th><th className="table-head">Result</th>
                </tr></thead>
                <tbody>
                  {results.map((r) => (
                    <tr key={r.id} className="transition hover:bg-slate-50">
                      <td className="table-cell num text-xs font-semibold">{r.id}</td>
                      <td className="table-cell text-xs">{r.name}</td>
                      <td className="table-cell text-xs">{categoryName(r.category)}</td>
                      <td className="table-cell num text-xs text-slate-500">{r.expected}</td>
                      <td className="table-cell num text-xs">{r.actual}</td>
                      <td className="table-cell">
                        <Chip size="small" label={r.passed ? 'PASS' : 'FAIL'}
                          sx={{ background: r.passed ? '#e8f5e9' : '#ffebee', color: r.passed ? '#2E7D32' : '#C62828', fontWeight: 700 }} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
      {!run && !loading && (
        <div className="card-surface flex min-h-[420px] flex-col items-center justify-center gap-3 text-center">
          <span className="grid h-14 w-14 place-items-center rounded-2xl bg-hsbc-red/10 text-hsbc-red"><FlaskConical size={26} /></span>
          <h2 className="text-lg font-semibold text-hsbc-navy">26 acceptance oracles are ready</h2>
          <p className="max-w-md text-sm text-slate-500">Run the suite to verify precision, tiering, day-count, NCI, backdated replay and reconciliation against the FRD golden fixtures.</p>
        </div>
      )}
    </PageShell>
  )
}
