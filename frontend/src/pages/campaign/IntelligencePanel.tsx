import { AlertTriangle, Ban, CheckCircle2 } from 'lucide-react'
import { ChannelName, ESTIMATE_NOTE, HealthPill } from '../../components/campaign-ui'
import { cx, Panel } from '../../components/ui'
import { count, money, percent } from '../../lib/format'
import type { Campaign } from '../../lib/types'
import type { EditableChannel, usePlanEditor } from './usePlanEditor'

/** Totals follow the typing. Risks come from the server and update when the change is saved. */
export function IntelligencePanel({ campaign, channels, totals }: {
  campaign: Campaign
  channels: EditableChannel[]
  totals: ReturnType<typeof usePlanEditor>['totals']
}) {
  const goal = campaign.brief.registrationGoal
  const best = channels.filter((c) => c.selected && c.estimatedRegistrations > 0)
    .sort((a, b) => b.estimatedRegistrations - a.estimatedRegistrations)[0]
  const warnings = campaign.plan.summary.warnings
  const failing = campaign.assets.filter((asset) => asset.state === 'BLOCKED')

  return (
    <Panel title="Campaign intelligence" action={<HealthPill status={campaign.health.status} />}>
      <Meter label="Goal progress" value={totals.goalAchievement} detail={`${count(totals.registrations)} of ${count(goal)}`} />
      <Meter label="Budget used" value={totals.utilization} over={totals.remaining < 0}
        detail={totals.remaining < 0 ? `${money(-totals.remaining)} over` : `${money(totals.remaining)} left`} />
      {best && (
        <div className="border-t border-line py-4">
          <p className="mb-2 text-[13px] text-ink-3">Strongest channel</p>
          <div className="flex items-center justify-between gap-3 text-sm">
            <ChannelName channel={best.channel} small />
            <span className="text-ink-2 tabular-nums">{count(best.estimatedRegistrations)} est.</span>
          </div>
        </div>
      )}
      <div className="border-t border-line pt-4">
        <p className="mb-2 text-[13px] text-ink-3">Risks and suggestions</p>
        <ul className="space-y-3 text-sm" aria-live="polite">
          {warnings.map((warning) => {
            const Icon = warning.blocking ? Ban : AlertTriangle
            return (
              <li key={warning.message} className="flex gap-2">
                <Icon size={15} className={cx('mt-0.5 shrink-0', warning.blocking ? 'text-bad' : 'text-warn')} aria-hidden />
                <div>
                  <p className="font-medium">{warning.message}</p>
                  <p className="mt-0.5 text-[13px] text-ink-2">{warning.suggestion}</p>
                </div>
              </li>
            )
          })}
          {failing.length > 0 && (
            <li className="flex gap-2">
              <Ban size={15} className="mt-0.5 shrink-0 text-bad" aria-hidden />
              <div>
                <p className="font-medium">Failed checks: {failing.map((asset) => asset.name).join(', ')}.</p>
                <p className="mt-0.5 text-[13px] text-ink-2">Open Creative to see each problem and its fix.</p>
              </div>
            </li>
          )}
          {warnings.length === 0 && failing.length === 0 && (
            <li className="flex gap-2">
              <CheckCircle2 size={15} className="mt-0.5 shrink-0 text-good" aria-hidden />
              The plan meets its goal within budget.
            </li>
          )}
        </ul>
      </div>
      <p className="mt-5 border-t border-line pt-3 text-xs text-ink-3">{ESTIMATE_NOTE}</p>
    </Panel>
  )
}

function Meter({ label, value, detail, over }: { label: string; value: number; detail: string; over?: boolean }) {
  return (
    <div className="mb-4">
      <div className="flex items-baseline justify-between text-sm">
        <span className="text-ink-2">{label}</span>
        <span className="font-medium tabular-nums">{percent(value)}</span>
      </div>
      <div className="mt-1.5 h-1.5 overflow-hidden rounded-sm bg-line" aria-hidden>
        <div className={cx('h-full transition-[width] duration-300', over ? 'bg-bad' : 'bg-accent')} style={{ width: `${Math.min(100, value)}%` }} />
      </div>
      <p className={cx('mt-1 text-[13px] tabular-nums', over ? 'text-bad' : 'text-ink-3')}>{detail}</p>
    </div>
  )
}
