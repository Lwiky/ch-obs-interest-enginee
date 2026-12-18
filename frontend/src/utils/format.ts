export function money(value: number | string | null | undefined, currency = ''): string {
  if (value === null || value === undefined) return '—'
  const numeric = typeof value === 'string' ? Number(value) : value
  return `${currency}${numeric.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 5 })}`
}

export function percent(value: number | string): string {
  const numeric = typeof value === 'string' ? Number(value) : value
  return `${(numeric * 100).toFixed(5)}%`
}

export function statusTone(status: string): string {
  if (['CREDIT', 'BALANCED', 'POSTED', 'ACTIVE'].includes(status)) return 'bg-emerald-50 text-emerald-700 ring-emerald-200'
  if (['NCI', 'EXEMPTED', 'REVIEW'].includes(status)) return 'bg-amber-50 text-amber-700 ring-amber-200'
  if (['FAILED', 'RECONCILIATION_BREAK'].includes(status)) return 'bg-rose-50 text-rose-700 ring-rose-200'
  return 'bg-slate-50 text-slate-600 ring-slate-200'
}

export function categoryName(category: string): string {
  return {
    A: 'Tiering & modes',
    B: '2D pricing & overrides',
    C: 'Day-count & calendars',
    D: 'Negative credit interest',
    E: 'Operations & controls',
  }[category] ?? category
}
