import { Lock, Sparkles } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { BudgetInput } from '../../components/BudgetInput'
import { ChannelName, GoalRunway } from '../../components/campaign-ui'
import { Button, ButtonLink, cx, Dialog, Notice, Panel } from '../../components/ui'
import { api } from '../../lib/api'
import { CHANNELS } from '../../lib/channels'
import { count, money, percent } from '../../lib/format'
import { useCampaign } from './CampaignLayout'
import { IntelligencePanel } from './IntelligencePanel'
import { OptimizeDialog } from './OptimizeDialog'
import { type EditableChannel, usePlanEditor } from './usePlanEditor'

export default function PlanTab() {
  const { campaign, run } = useCampaign()
  const plan = usePlanEditor()
  const navigate = useNavigate()
  const [optimizing, setOptimizing] = useState(false)
  const [resetting, setResetting] = useState(false)
  const [busy, setBusy] = useState(false)
  const selected = plan.channels.filter((channel) => channel.selected)

  async function reset() {
    setBusy(true)
    await plan.flush()
    await run(() => api.regenerateRecommendations(campaign.id), 'Recommendations generated again')
    setBusy(false)
    setResetting(false)
  }

  return (
    <div className="grid items-start gap-5 xl:grid-cols-[minmax(0,1fr)_320px]">
      <div className="min-w-0 space-y-5">
        {plan.locked && (
          <Notice tone="neutral" icon={Lock} title="This plan is approved and locked">
            {campaign.status === 'LAUNCHED' ? 'The campaign has launched, so its plan can no longer change.' : 'To change channels or budgets, reopen it under Plan approval.'}
          </Notice>
        )}
        <Panel>
          <div className="flex flex-wrap items-end justify-between gap-x-8 gap-y-3">
            <dl className="flex flex-wrap gap-x-8 gap-y-3">
              <Figure label="Estimated registrations" value={count(plan.totals.registrations)} />
              <Figure label="Of goal" value={percent(plan.totals.goalAchievement)} />
              <Figure label="Selected budget" value={money(plan.totals.spend)} />
              <Figure label={plan.totals.remaining < 0 ? 'Over budget' : 'Remaining'} value={money(Math.abs(plan.totals.remaining))} bad={plan.totals.remaining < 0} />
            </dl>
            <p className="text-[13px] text-ink-3" role="status">{plan.locked ? '' : plan.hasInvalid ? 'Fix the marked budget to save' : plan.dirty ? 'Saving' : 'All changes saved'}</p>
          </div>
          <div className="mt-4">
            <GoalRunway legend goal={campaign.brief.registrationGoal}
              channels={selected.map((c) => ({ channel: c.channel, registrations: c.estimatedRegistrations }))} />
          </div>
          <BudgetSplit channels={selected} />
        </Panel>

        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="text-base">Recommended channels</h2>
          {!plan.locked && (
            <div className="flex flex-wrap gap-2">
              <Button small variant="quiet" onClick={() => setResetting(true)}>Generate again</Button>
              <ButtonLink small to="../brief">Edit brief</ButtonLink>
              <Button small icon={Sparkles} disabled={selected.length === 0 || plan.hasInvalid}
                onClick={async () => { if (await plan.flush()) setOptimizing(true) }}>Optimize allocation</Button>
            </div>
          )}
        </div>
        <ul className="grid gap-4 lg:grid-cols-2">
          {plan.channels.map((channel) => (
            <RecommendationCard key={channel.channel} channel={channel} locked={plan.locked}
              onBudget={(text) => plan.setBudget(channel, text)} onSelect={(value) => plan.setSelected(channel, value)} />
          ))}
        </ul>
        {!plan.locked && (
          <div className="flex justify-end">
            <Button variant="primary" disabled={plan.hasInvalid || selected.length === 0}
              onClick={async () => { if (await plan.flush()) navigate('../approval') }}>Continue to plan approval</Button>
          </div>
        )}
      </div>
      <div className="xl:sticky xl:top-8"><IntelligencePanel campaign={campaign} channels={plan.channels} totals={plan.totals} /></div>

      {optimizing && <OptimizeDialog onClose={() => setOptimizing(false)} />}
      <Dialog open={resetting} onClose={() => setResetting(false)} title="Generate recommendations again?"
        footer={<><Button onClick={() => setResetting(false)}>Keep my changes</Button><Button variant="primary" busy={busy} onClick={reset}>Generate again</Button></>}>
        <p className="text-sm text-ink-2">Every channel is selected again and returns to its recommended budget. Your budget changes are replaced.</p>
      </Dialog>
    </div>
  )
}

function Figure({ label, value, bad }: { label: string; value: string; bad?: boolean }) {
  return (
    <div className="flex flex-col-reverse">
      <dt className="text-[13px] text-ink-3">{label}</dt>
      <dd className={cx('text-xl font-semibold tracking-tight tabular-nums', bad && 'text-bad')}>{value}</dd>
    </div>
  )
}

function BudgetSplit({ channels }: { channels: EditableChannel[] }) {
  const funded = channels.filter((channel) => channel.budget > 0)
  if (funded.length === 0) return null
  const total = funded.reduce((sum, channel) => sum + channel.budget, 0)
  return (
    <div className="mt-5 border-t border-line pt-4">
      <p className="mb-2 text-[13px] text-ink-2">Budget allocation</p>
      <div className="flex h-3 gap-0.5 overflow-hidden rounded-[4px]" role="img"
        aria-label={funded.map((c) => `${CHANNELS[c.channel].label} ${percent((c.budget / total) * 100)}`).join(', ')}>
        {funded.map((c) => (
          <div key={c.channel} title={`${CHANNELS[c.channel].label}: ${money(c.budget)}, ${percent((c.budget / total) * 100)}`}
            className="transition-[flex-grow] duration-300" style={{ flexGrow: c.budget, background: CHANNELS[c.channel].color }} />
        ))}
      </div>
    </div>
  )
}

function RecommendationCard({ channel, locked, onBudget, onSelect }: {
  channel: EditableChannel
  locked: boolean
  onBudget: (text: string) => void
  onSelect: (selected: boolean) => void
}) {
  const { label } = CHANNELS[channel.channel]
  return (
    <li className={cx('flex flex-col rounded-lg border border-line p-5', !channel.selected && 'bg-wash')}>
      <div className="flex items-center justify-between gap-3">
        <ChannelName channel={channel.channel} />
        <label className="flex cursor-pointer items-center gap-2 text-[13px] text-ink-2">
          {channel.selected ? 'Included' : 'Not included'}
          <input type="checkbox" checked={channel.selected} disabled={locked} onChange={(e) => onSelect(e.target.checked)}
            aria-label={`Include ${label}`} className="size-4 accent-accent" />
        </label>
      </div>
      <p className="mt-3.5 text-sm">{channel.rationale}</p>
      <dl className="mt-3 grid grid-cols-[76px_1fr] gap-x-3 gap-y-1.5 text-[13px]">
        <dt className="text-ink-3">Objective</dt><dd>{channel.objective}</dd>
        <dt className="text-ink-3">Audience</dt><dd>{channel.audience}</dd>
        <dt className="text-ink-3">Cost basis</dt><dd>{channel.basis}</dd>
      </dl>
      <div className="mt-auto pt-4">
        <div className="flex items-start justify-between gap-4 border-t border-line pt-4">
          <div className="text-[13px]">
            <p className="font-medium">Budget</p>
            <p className="text-ink-3">
              {channel.budget === channel.recommendedBudget ? 'As recommended'
                : locked ? `Recommended ${money(channel.recommendedBudget)}`
                  : <button type="button" className="text-accent-deep hover:underline" onClick={() => onBudget(String(channel.recommendedBudget))}>Use {money(channel.recommendedBudget)}</button>}
            </p>
          </div>
          <BudgetInput channel={channel} disabled={locked || !channel.selected} onChange={onBudget} />
        </div>
        <p className="mt-3 text-sm tabular-nums">
          {channel.selected ? (
            <><span className="font-semibold">{count(channel.estimatedRegistrations)} registrations</span>
              <span className="text-ink-2"> at {money(channel.costPerRegistration)} each, {percent(channel.goalContribution)} of the goal</span></>
          ) : <span className="text-ink-2">Would add {count(channel.estimatedRegistrations)} registrations at {money(channel.costPerRegistration)} each</span>}
        </p>
      </div>
    </li>
  )
}
