import { AlertCircle, LoaderCircle, type LucideIcon, X } from 'lucide-react'
import {
  type ButtonHTMLAttributes, type ComponentProps, type ReactNode, useEffect, useId, useRef,
} from 'react'
import { Link } from 'react-router-dom'
import { messageOf } from '../lib/api'

export const cx = (...names: (string | false | null | undefined)[]) => names.filter(Boolean).join(' ')

const VARIANTS = {
  primary: 'bg-accent text-white hover:bg-accent-deep',
  secondary: 'border border-line-strong bg-white hover:bg-wash',
  quiet: 'text-ink-2 hover:bg-wash hover:text-ink',
  danger: 'border border-line-strong bg-white text-bad hover:bg-bad-wash',
}
const buttonStyle = (variant: keyof typeof VARIANTS, small?: boolean) =>
  cx('inline-flex items-center justify-center gap-2 rounded-md font-medium whitespace-nowrap transition-colors',
    'disabled:cursor-not-allowed disabled:opacity-50',
    small ? 'h-8 px-2.5 text-[13px]' : 'h-9 px-3.5 text-sm', VARIANTS[variant])

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: keyof typeof VARIANTS
  small?: boolean
  busy?: boolean
  icon?: LucideIcon
}

export function Button({ variant = 'secondary', small, busy, icon: Icon, children, disabled, className, ...rest }: ButtonProps) {
  return (
    <button type="button" className={cx(buttonStyle(variant, small), className)} disabled={disabled || busy}
      aria-busy={busy || undefined} {...rest}>
      {busy ? <LoaderCircle size={16} className="animate-spin" aria-hidden /> : Icon && <Icon size={16} aria-hidden />}
      {children}
    </button>
  )
}

export function ButtonLink({ variant = 'secondary', small, icon: Icon, children, ...rest }:
  ComponentProps<typeof Link> & { variant?: keyof typeof VARIANTS; small?: boolean; icon?: LucideIcon }) {
  return (
    <Link className={buttonStyle(variant, small)} {...rest}>
      {Icon && <Icon size={16} aria-hidden />}
      {children}
    </Link>
  )
}

export const inputStyle = (invalid?: boolean) =>
  cx('w-full rounded-md border bg-white px-3 py-2 text-sm placeholder:text-ink-3 disabled:bg-wash disabled:text-ink-2',
    invalid ? 'border-bad' : 'border-line-strong')

/** Label, hint and error wired to one control. The child receives the props it needs to be announced correctly. */
export function Field({ label, hint, error, aside, children }: {
  label: string
  hint?: string
  error?: string
  aside?: ReactNode
  children: (control: { id: string; 'aria-describedby'?: string; 'aria-invalid'?: true; className: string }) => ReactNode
}) {
  const id = useId()
  const note = error ?? hint
  return (
    <div>
      <div className="mb-1.5 flex items-baseline justify-between gap-3">
        <label htmlFor={id} className="text-sm font-medium">{label}</label>
        {aside}
      </div>
      {children({
        id,
        className: inputStyle(!!error),
        ...(note ? { 'aria-describedby': `${id}-note` } : {}),
        ...(error ? { 'aria-invalid': true as const } : {}),
      })}
      {note && <p id={`${id}-note`} className={cx('mt-1.5 text-[13px]', error ? 'text-bad' : 'text-ink-3')}>{note}</p>}
    </div>
  )
}

export function PageHeader({ title, children, actions }: { title: string; children?: ReactNode; actions?: ReactNode }) {
  useEffect(() => {
    document.title = `${title} | EDMO 360`
  }, [title])
  return (
    <header className="mb-6 flex flex-wrap items-start justify-between gap-4">
      <div className="min-w-0">
        <h1 className="text-[22px] leading-tight">{title}</h1>
        {children && <div className="mt-1 max-w-[70ch] text-sm text-ink-2">{children}</div>}
      </div>
      {actions && <div className="flex flex-wrap gap-2">{actions}</div>}
    </header>
  )
}

export function Panel({ title, note, action, children, className }: {
  title?: string
  note?: ReactNode
  action?: ReactNode
  children: ReactNode
  className?: string
}) {
  return (
    <section className={cx('min-w-0 rounded-lg border border-line bg-white p-5', className)}>
      {title && (
        <div className="mb-4 flex items-start justify-between gap-3">
          <div>
            <h2 className="text-[15px]">{title}</h2>
            {note && <p className="mt-0.5 text-[13px] text-ink-3">{note}</p>}
          </div>
          {action}
        </div>
      )}
      {children}
    </section>
  )
}

const TONES = {
  good: 'bg-good-wash text-good',
  warn: 'bg-warn-wash text-warn',
  bad: 'bg-bad-wash text-bad',
  accent: 'bg-accent-wash text-accent-deep',
  neutral: 'bg-wash text-ink-2 ring-1 ring-inset ring-line',
}
export type Tone = keyof typeof TONES

export function Pill({ tone, icon: Icon, children }: { tone: Tone; icon?: LucideIcon; children: ReactNode }) {
  return (
    <span className={cx('inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-xs font-medium whitespace-nowrap', TONES[tone])}>
      {Icon && <Icon size={12} aria-hidden />}
      {children}
    </span>
  )
}

export function Notice({ tone, title, children, icon: Icon = AlertCircle }: {
  tone: 'good' | 'warn' | 'bad' | 'accent' | 'neutral'
  title?: ReactNode
  children?: ReactNode
  icon?: LucideIcon
}) {
  return (
    <div className={cx('flex gap-2.5 rounded-md px-3.5 py-3 text-sm', TONES[tone])}>
      <Icon size={17} className="mt-0.5 shrink-0" aria-hidden />
      <div className="min-w-0">
        {title && <p className="font-medium">{title}</p>}
        {children && <div className={cx(tone !== 'neutral' && 'text-ink-2')}>{children}</div>}
      </div>
    </div>
  )
}

export function EmptyState({ title, children, action }: { title: string; children: ReactNode; action?: ReactNode }) {
  return (
    <div className="flex flex-col items-start gap-3 rounded-lg border border-dashed border-line-strong px-6 py-10">
      <div>
        <h2 className="text-base">{title}</h2>
        <p className="mt-1 max-w-[60ch] text-sm text-ink-2">{children}</p>
      </div>
      {action}
    </div>
  )
}

export function ErrorState({ error, onRetry }: { error: unknown; onRetry: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-start gap-3 rounded-lg border border-line px-6 py-10">
      <div>
        <h2 className="text-base">This page could not be loaded</h2>
        <p className="mt-1 text-sm text-ink-2">{messageOf(error)}</p>
      </div>
      <Button onClick={onRetry}>Try again</Button>
    </div>
  )
}

export function Loading({ rows = 4 }: { rows?: number }) {
  return (
    <div role="status" className="space-y-3">
      <span className="sr-only">Loading</span>
      <div className="h-7 w-56 animate-pulse rounded bg-line" />
      {Array.from({ length: rows }, (_, i) => <div key={i} className="h-20 animate-pulse rounded-lg bg-wash" />)}
    </div>
  )
}

/** A native modal dialog: focus trapping, Escape and focus return come from the browser. */
export function Dialog({ open, onClose, title, children, footer, wide }: {
  open: boolean
  onClose: () => void
  title: string
  children: ReactNode
  footer: ReactNode
  wide?: boolean
}) {
  const ref = useRef<HTMLDialogElement>(null)
  const titleId = useId()
  useEffect(() => {
    const dialog = ref.current
    if (open && !dialog?.open) dialog?.showModal()
    if (!open && dialog?.open) dialog.close()
  }, [open])
  return (
    <dialog ref={ref} aria-labelledby={titleId} onClose={onClose}
      className={cx('max-h-[88vh] w-[calc(100vw-2rem)] rounded-lg bg-white text-ink shadow-xl', wide ? 'max-w-3xl' : 'max-w-lg')}>
      {open && (
        <div className="flex max-h-[88vh] flex-col">
          <div className="flex items-start justify-between gap-4 px-6 pt-5">
            <h2 id={titleId} className="text-lg">{title}</h2>
            <button type="button" onClick={onClose} aria-label="Close" className="-mr-1.5 rounded p-1.5 text-ink-3 hover:bg-wash">
              <X size={18} aria-hidden />
            </button>
          </div>
          <div className="overflow-y-auto px-6 py-4">{children}</div>
          <div className="flex flex-wrap justify-end gap-2 border-t border-line px-6 py-4">{footer}</div>
        </div>
      )}
    </dialog>
  )
}
