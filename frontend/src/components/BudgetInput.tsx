import type { EditableChannel } from '../pages/campaign/usePlanEditor'
import { CHANNELS } from '../lib/channels'
import { cx, inputStyle } from './ui'

export function BudgetInput({ channel, disabled, onChange }: {
  channel: EditableChannel
  disabled: boolean
  onChange: (text: string) => void
}) {
  const errorId = `budget-error-${channel.channel}`
  return (
    <div className="w-28">
      <div className="relative">
        <span className="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-sm text-ink-3" aria-hidden>$</span>
        <input inputMode="decimal" aria-label={`${CHANNELS[channel.channel].label} budget in dollars`} value={channel.budgetText} disabled={disabled}
          aria-invalid={channel.invalid || undefined} aria-describedby={channel.invalid ? errorId : undefined}
          onChange={(e) => onChange(e.target.value)} className={cx(inputStyle(channel.invalid), 'pl-6 text-right tabular-nums')} />
      </div>
      {channel.invalid && <p id={errorId} className="mt-1 text-xs text-bad">Enter $0 to $1,000,000</p>}
    </div>
  )
}
