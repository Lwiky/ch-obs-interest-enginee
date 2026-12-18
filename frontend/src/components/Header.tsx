import { Activity, Calculator, Database, FlaskConical, Settings2 } from 'lucide-react'

export type PageKey = 'simulator' | 'admin' | 'ledger' | 'tests'

const tabs: { key: PageKey; label: string; icon: typeof Calculator }[] = [
  { key: 'simulator', label: 'Interest Simulator', icon: Calculator },
  { key: 'admin', label: 'Scheme Admin', icon: Settings2 },
  { key: 'ledger', label: 'Accrual Ledger', icon: Database },
  { key: 'tests', label: 'Golden Test Runner', icon: FlaskConical },
]

interface Props {
  page: PageKey
  onNavigate: (page: PageKey) => void
}

export default function Header({ page, onNavigate }: Props) {
  return (
    <header className="fixed inset-x-0 top-0 z-50 h-[72px] border-b border-slate-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-full max-w-[1500px] items-center gap-6 px-6">
        <button onClick={() => onNavigate('simulator')} className="group flex cursor-pointer items-center gap-3 border-0 bg-transparent p-0">
          <span className="grid h-9 w-8 place-items-center bg-hsbc-red text-lg font-bold text-white [clip-path:polygon(25%_0,75%_0,100%_50%,75%_100%,25%_100%,0_50%)]">H</span>
          <span className="text-left">
            <span className="block text-[15px] font-semibold leading-tight tracking-tight text-hsbc-navy">HSBC · OBS</span>
            <span className="block text-[10px] font-medium uppercase tracking-[0.16em] text-slate-500">Credit Interest Engine</span>
          </span>
        </button>
        <nav className="flex h-full flex-1 items-stretch gap-1" aria-label="Primary">
          {tabs.map(({ key, label, icon: Icon }) => (
            <button
              key={key}
              onClick={() => onNavigate(key)}
              className={`relative flex cursor-pointer items-center gap-2 border-0 bg-transparent px-4 text-[13px] font-medium transition ${page === key ? 'text-hsbc-red' : 'text-slate-600 hover:text-hsbc-navy'}`}
            >
              <Icon size={16} strokeWidth={1.8} />
              <span className="hidden lg:inline">{label}</span>
              {page === key && <span className="absolute inset-x-3 bottom-0 h-[3px] rounded-t bg-hsbc-red" />}
            </button>
          ))}
        </nav>
        <div className="hidden items-center gap-2 rounded-full bg-slate-100 px-3 py-1.5 text-xs font-medium text-slate-600 md:flex">
          <Activity size={13} className="text-emerald-600" />
          Deterministic mode · FRD v1.0
        </div>
      </div>
    </header>
  )
}
