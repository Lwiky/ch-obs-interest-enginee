import type { ReactNode } from 'react'

interface Props {
  eyebrow: string
  title: string
  description: string
  actions?: ReactNode
  children: ReactNode
}

export default function PageShell({ eyebrow, title, description, actions, children }: Props) {
  return (
    <main className="min-h-screen pt-[72px]">
      <div className="mx-auto max-w-[1500px] px-6 pb-16 pt-8">
        <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
          <div>
            <p className="label mb-1 text-hsbc-red">{eyebrow}</p>
            <h1 className="text-[28px] font-semibold tracking-tight text-hsbc-navy">{title}</h1>
            <p className="mt-1 max-w-3xl text-sm text-slate-500">{description}</p>
          </div>
          {actions}
        </div>
        {children}
      </div>
    </main>
  )
}
