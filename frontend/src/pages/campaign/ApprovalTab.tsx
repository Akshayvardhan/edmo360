import { CheckCircle2 } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { BudgetInput } from '../../components/BudgetInput'
import { ChannelName, GoalRunway } from '../../components/campaign-ui'
import { Button, ButtonLink, Dialog, EmptyState, Notice, Panel } from '../../components/ui'
import { api } from '../../lib/api'
import { CHANNELS } from '../../lib/channels'
import { count, money, percent, plural, timestamp } from '../../lib/format'
import { useCampaign } from './CampaignLayout'
import { IntelligencePanel } from './IntelligencePanel'
import { usePlanEditor } from './usePlanEditor'

export default function ApprovalTab() {
  const { campaign, run } = useCampaign()
  const plan = usePlanEditor()
  const navigate = useNavigate()
  const [dialog, setDialog] = useState<'approve' | 'reopen' | null>(null)
  const [busy, setBusy] = useState(false)
  const selected = plan.channels.filter((channel) => channel.selected)
  const blockers = campaign.plan.summary.warnings.filter((warning) => warning.blocking)

  async function act(action: () => Promise<typeof campaign>, success: string) {
    setBusy(true)
    const done = await run(action, success)
    setBusy(false)
    setDialog(null)
    return done
  }

  if (selected.length === 0) {
    return <EmptyState title="No channels selected" action={<ButtonLink to="../plan" variant="primary">Choose channels</ButtonLink>}>A plan needs at least one channel before it can be approved.</EmptyState>
  }

  return (
    <div className="grid items-start gap-5 xl:grid-cols-[minmax(0,1fr)_320px]">
      <div className="min-w-0 space-y-5">
        {plan.locked && campaign.plan.approvedAt && (
          <Notice tone="good" icon={CheckCircle2} title={`Approved by ${campaign.plan.approvedBy}`}>{timestamp(campaign.plan.approvedAt)}</Notice>
        )}
        {!plan.locked && blockers.length > 0 && !plan.dirty && (
          <Notice tone="bad" title="This plan cannot be approved yet">{blockers.map((b) => <p key={b.message}>{b.message} {b.suggestion}</p>)}</Notice>
        )}
        <Panel title="Campaign plan" note={`${plural(selected.length, 'channel')} selected`}>
          <GoalRunway goal={campaign.brief.registrationGoal} channels={selected.map((c) => ({ channel: c.channel, registrations: c.estimatedRegistrations }))} />
          <div className="mt-5 overflow-x-auto">
            <table className="w-full min-w-[640px] text-sm">
              <thead className="border-b border-line text-[13px] text-ink-2">
                <tr>
                  <th scope="col" className="py-2 text-left font-medium">Channel</th>
                  <th scope="col" className="py-2 text-right font-medium">Cost per registration</th>
                  <th scope="col" className="py-2 pr-3 text-right font-medium">Budget</th>
                  <th scope="col" className="py-2 text-right font-medium">Est. registrations</th>
                  <th scope="col" className="py-2 text-right font-medium">Of goal</th>
                  {!plan.locked && <th scope="col"><span className="sr-only">Remove</span></th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-line tabular-nums">
                {selected.map((channel) => (
                  <tr key={channel.channel}>
                    <td className="py-2.5"><ChannelName channel={channel.channel} small /></td>
                    <td className="text-right">{money(channel.costPerRegistration)}</td>
                    <td className="py-2 pl-4">
                      {plan.locked ? <p className="pr-3 text-right">{money(channel.budget)}</p>
                        : <div className="flex justify-end"><BudgetInput channel={channel} disabled={false} onChange={(text) => plan.setBudget(channel, text)} /></div>}
                    </td>
                    <td className="text-right">{count(channel.estimatedRegistrations)}</td>
                    <td className="text-right">{percent(channel.goalContribution)}</td>
                    {!plan.locked && (
                      <td className="pl-3 text-right">
                        <Button small variant="quiet" aria-label={`Remove ${CHANNELS[channel.channel].label}`} onClick={() => plan.setSelected(channel, false)}>Remove</Button>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
              <tfoot className="border-t border-line-strong font-semibold tabular-nums">
                <tr>
                  <td className="py-3" colSpan={2}>Total</td>
                  <td className="pr-3 text-right">{money(plan.totals.spend)}</td>
                  <td className="text-right">{count(plan.totals.registrations)}</td>
                  <td className="text-right">{percent(plan.totals.goalAchievement)}</td>
                  {!plan.locked && <td />}
                </tr>
              </tfoot>
            </table>
          </div>
        </Panel>
        <div className="flex flex-wrap justify-end gap-2">
          {plan.locked ? (
            <>
              {campaign.status === 'IN_REVIEW' && <Button onClick={() => setDialog('reopen')}>Reopen plan</Button>}
              <ButtonLink to="../creative" variant="primary">Go to creative</ButtonLink>
            </>
          ) : (
            <>
              <ButtonLink to="../plan">Back to plan</ButtonLink>
              <Button variant="primary" disabled={plan.hasInvalid || plan.dirty || blockers.length > 0} onClick={() => setDialog('approve')}>Approve plan</Button>
            </>
          )}
        </div>
      </div>
      <IntelligencePanel campaign={campaign} channels={plan.channels} totals={plan.totals} />

      <Dialog open={dialog === 'approve'} onClose={() => setDialog(null)} title="Approve this plan?" footer={
        <>
          <Button onClick={() => setDialog(null)}>Cancel</Button>
          <Button variant="primary" busy={busy} onClick={async () => {
            if (await act(() => api.approvePlan(campaign.id), 'Plan approved. Assets are ready to review')) navigate('../creative')
          }}>Approve plan</Button>
        </>
      }>
        <div className="space-y-4 text-sm">
          <p className="text-ink-2">
            {plural(selected.length, 'channel')} with {money(plan.totals.spend)} of {money(campaign.brief.paidBudget)}, for an estimated {count(plan.totals.registrations)} registrations
            ({percent(plan.totals.goalAchievement)} of the goal).
          </p>
          {campaign.plan.summary.warnings.length > 0 && (
            <Notice tone="warn" title="You are approving with these risks">{campaign.plan.summary.warnings.map((w) => <p key={w.message}>{w.message}</p>)}</Notice>
          )}
          <p className="text-ink-2">Budgets are locked and copy is drafted for every channel, the landing page and the registration form. The approval is recorded under your name.</p>
        </div>
      </Dialog>
      <Dialog open={dialog === 'reopen'} onClose={() => setDialog(null)} title="Reopen this plan?" footer={
        <>
          <Button onClick={() => setDialog(null)}>Cancel</Button>
          <Button variant="primary" busy={busy} onClick={() => act(() => api.reopenPlan(campaign.id), 'Plan reopened')}>Reopen plan</Button>
        </>
      }>
        <p className="text-sm text-ink-2">The plan needs a new approval before launch. Existing assets are kept: approving again only drafts ads for added channels and removes ads for dropped ones.</p>
      </Dialog>
    </div>
  )
}
