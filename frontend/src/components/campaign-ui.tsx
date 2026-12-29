import { AlertTriangle, Ban, CheckCircle2, Clock, type LucideIcon, Rocket } from 'lucide-react'
import { byChannelOrder, CHANNELS } from '../lib/channels'
import { count, percent, STATUSES } from '../lib/format'
import type { ApprovalProgress, CampaignStatus, Channel, HealthStatus, ReviewState } from '../lib/types'
import { cx, Pill, type Tone } from './ui'

export function ChannelName({ channel, small }: { channel: Channel; small?: boolean }) {
  const { label, color, icon: Icon } = CHANNELS[channel]
  return (
    <span className="inline-flex min-w-0 items-center gap-2.5">
      <span className={cx('grid shrink-0 place-items-center rounded-md text-white', small ? 'size-6' : 'size-8')} style={{ background: color }}>
        <Icon size={small ? 13 : 16} aria-hidden />
      </span>
      <span className="min-w-0 font-medium">{label}</span>
    </span>
  )
}

export function StatusPill({ status }: { status: CampaignStatus }) {
  const tone: Record<CampaignStatus, Tone> = { PLANNING: 'neutral', IN_REVIEW: 'accent', LAUNCHED: 'good' }
  return <Pill tone={tone[status]} icon={status === 'LAUNCHED' ? Rocket : undefined}>{STATUSES[status]}</Pill>
}

const HEALTH: Record<HealthStatus, { label: string; tone: Tone; icon: LucideIcon }> = {
  HEALTHY: { label: 'Healthy', tone: 'good', icon: CheckCircle2 },
  NEEDS_ATTENTION: { label: 'Needs attention', tone: 'warn', icon: AlertTriangle },
  BLOCKED: { label: 'Blocked', tone: 'bad', icon: Ban },
}
export function HealthPill({ status }: { status: HealthStatus }) {
  const { label, tone, icon } = HEALTH[status]
  return <Pill tone={tone} icon={icon}>{label}</Pill>
}

const REVIEW: Record<ReviewState, { label: string; tone: Tone; icon: LucideIcon }> = {
  APPROVED: { label: 'Approved', tone: 'good', icon: CheckCircle2 },
  PENDING: { label: 'Pending', tone: 'neutral', icon: Clock },
  BLOCKED: { label: 'Blocked', tone: 'bad', icon: Ban },
}
export function ReviewPill({ state }: { state: ReviewState }) {
  const { label, tone, icon } = REVIEW[state]
  return <Pill tone={tone} icon={icon}>{label}</Pill>
}

export function ApprovalTracker({ progress }: { progress: ApprovalProgress }) {
  const parts = [
    { label: 'approved', value: progress.approved, color: 'bg-good' },
    { label: 'pending', value: progress.pending, color: 'bg-line-strong' },
    { label: 'blocked', value: progress.blocked, color: 'bg-bad' },
  ]
  return (
    <div>
      <div className="flex h-2 gap-0.5 overflow-hidden rounded-sm" aria-hidden>
        {parts.filter((part) => part.value > 0).map((part) => (
          <div key={part.label} className={part.color} style={{ flexGrow: part.value }} />
        ))}
      </div>
      <p className="mt-2 flex flex-wrap gap-x-4 gap-y-1 text-[13px] text-ink-2">
        {parts.map((part) => (
          <span key={part.label} className="inline-flex items-center gap-1.5">
            <span className={cx('size-2 rounded-sm', part.color)} aria-hidden />
            <span className="tabular-nums">{part.value}</span> {part.label}
          </span>
        ))}
      </p>
    </div>
  )
}

/**
 * The goal runway: each channel's estimated registrations laid end to end against the campaign goal.
 * It answers the planner's main question, how far does this plan get us, in one line.
 */
export function GoalRunway({ channels, goal, legend }: {
  channels: { channel: Channel; registrations: number }[]
  goal: number
  legend?: boolean
}) {
  const active = byChannelOrder(channels.filter((item) => item.registrations > 0))
  const total = active.reduce((sum, item) => sum + item.registrations, 0)
  const scale = Math.max(goal, total) * (total > goal ? 1.04 : 1)
  const goalAt = (goal / scale) * 100
  const summary = `${count(total)} of ${count(goal)} registrations, ${percent((total / goal) * 100)} of the goal. `
    + active.map((item) => `${CHANNELS[item.channel].label}: ${item.registrations}`).join(', ')

  return (
    <div>
      <div role="img" aria-label={summary} className="relative pt-5">
        <div className="absolute top-0 text-xs whitespace-nowrap text-ink-2" style={{ right: `${100 - goalAt}%` }}>
          Goal {count(goal)}
        </div>
        <div className="flex h-7 gap-0.5 overflow-hidden rounded-[4px] bg-line/60">
          {active.map((item) => (
            <div key={item.channel} title={`${CHANNELS[item.channel].label}: ${count(item.registrations)}`}
              className="transition-[width] duration-300"
              style={{ width: `${(item.registrations / scale) * 100}%`, background: CHANNELS[item.channel].color }} />
          ))}
        </div>
        <div className="absolute top-5 -mt-1 h-9 w-0.5 bg-ink" style={{ left: `calc(${goalAt}% - 2px)` }} />
      </div>
      {legend && (
        <ul className="mt-3 flex flex-wrap gap-x-4 gap-y-1.5 text-[13px] text-ink-2">
          {active.map((item) => (
            <li key={item.channel} className="inline-flex items-center gap-1.5">
              <span className="size-2.5 rounded-sm" style={{ background: CHANNELS[item.channel].color }} aria-hidden />
              {CHANNELS[item.channel].label}
              <span className="font-medium text-ink tabular-nums">{count(item.registrations)}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}

/** Compact goal progress for tables. */
export function GoalMeter({ value, goal }: { value: number; goal: number }) {
  const reached = value >= goal
  return (
    <div className="min-w-32">
      <p className="text-[13px] tabular-nums">
        {count(value)} <span className="text-ink-3">of {count(goal)}</span>
      </p>
      <div className="mt-1.5 h-1.5 overflow-hidden rounded-sm bg-line" aria-hidden>
        <div className={cx('h-full', reached ? 'bg-good' : 'bg-accent')} style={{ width: `${Math.min(100, (value / goal) * 100)}%` }} />
      </div>
    </div>
  )
}

export const ESTIMATE_NOTE = 'Estimates use planning assumptions, not advertising platform forecasts.'
