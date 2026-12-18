interface Props {
  label: string
  value: string
  hint?: string
  accent?: boolean
  mono?: boolean
}

export default function PrecisionCard({ label, value, hint, accent, mono = true }: Props) {
  return (
    <div className={`card-surface relative overflow-hidden p-4 transition hover:-translate-y-0.5 hover:shadow-lg ${accent ? 'border-l-[3px] border-l-hsbc-red' : ''}`}>
      <p className="label">{label}</p>
      <p className={`mt-2 font-semibold text-hsbc-navy ${mono ? 'num' : ''} ${value.length > 14 ? 'text-[13px]' : 'text-lg'}`}>{value}</p>
      {hint && <p className="mt-1 text-xs text-slate-500">{hint}</p>}
    </div>
  )
}
