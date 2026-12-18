import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import type { TierSlice } from '../api/types'
import { money } from '../utils/format'

interface Props {
  slices: TierSlice[]
  currency: string
}

export default function TierBreakdownTable({ slices, currency }: Props) {
  if (slices.length === 0) {
    return <div className="card-surface p-6 text-sm text-slate-500">No tier slices were created for this calculation.</div>
  }
  const chartData = slices.map((slice) => ({ name: `Tier ${slice.tierIndex}`, amount: Number(slice.amount) }))
  return (
    <div className="grid gap-4 lg:grid-cols-[1.4fr_1fr]">
      <div className="card-surface overflow-hidden">
        <div className="border-b border-slate-200 px-4 py-3">
          <h3 className="text-sm font-semibold text-hsbc-navy">Tier slice allocation</h3>
          <p className="text-xs text-slate-500">Each slice is priced at its own tier factor under strict BigDecimal arithmetic.</p>
        </div>
        <table className="w-full">
          <thead><tr>
            <th className="table-head">Tier</th><th className="table-head">Band</th>
            <th className="table-head text-right">Slice</th><th className="table-head text-right">Daily factor</th>
          </tr></thead>
          <tbody>
            {slices.map((slice) => (
              <tr key={slice.tierIndex} className="transition hover:bg-slate-50">
                <td className="table-cell font-semibold text-hsbc-navy">T{slice.tierIndex}</td>
                <td className="table-cell num text-xs">{money(slice.lower, currency)} – {money(slice.upper, currency)}</td>
                <td className="table-cell num text-right">{money(slice.amount, currency)}</td>
                <td className="table-cell num text-right text-xs">{slice.factor}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="card-surface p-4">
        <h3 className="text-sm font-semibold text-hsbc-navy">Slice weights</h3>
        <div className="mt-3 h-56">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData} margin={{ top: 8, right: 8, bottom: 4, left: 0 }}>
              <CartesianGrid strokeDasharray="3 3" vertical={false} />
              <XAxis dataKey="name" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 10 }} width={58} />
              <Tooltip formatter={(v) => money(Number(v), currency)} />
              <Bar dataKey="amount" fill="#DB0011" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  )
}
