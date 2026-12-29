import { ApprovalTracker, GoalMeter, HealthPill } from '../components/campaign-ui'
import { ButtonLink, EmptyState, ErrorState, Loading, PageHeader, Panel } from '../components/ui'
import { api } from '../lib/api'
import { eventDate, money, plural } from '../lib/format'
import { useResource } from '../lib/useResource'

export default function ApprovalsPage() {
  const { data, error, reload } = useResource(api.campaigns)
  if (error && !data) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />

  const plans = data.filter((c) => c.status === 'PLANNING')
  const open = data.filter((c) => c.status === 'IN_REVIEW' && c.approvals.approved < c.approvals.total)
  const ready = data.filter((c) => c.status === 'IN_REVIEW' && c.approvals.approved === c.approvals.total)

  return (
    <>
      <PageHeader title="Approvals">Everything waiting for a decision, soonest event first.</PageHeader>
      {plans.length + open.length + ready.length === 0 ? (
        <EmptyState title="You're all caught up" action={<ButtonLink to="/planner" variant="primary">Create campaign</ButtonLink>}>
          New plans and assets appear here when they need approval.
        </EmptyState>
      ) : (
        <div className="space-y-5">
          {plans.length > 0 && (
            <Panel title="Campaign plans" note="Approve channels and budgets to start drafting assets">
              <Rows items={plans} action={(id) => <ButtonLink small to={`/campaigns/${id}/approval`}>Review plan</ButtonLink>}
                detail={(c) => <GoalMeter value={c.estimatedRegistrations} goal={c.registrationGoal} />} />
            </Panel>
          )}
          {open.length > 0 && (
            <Panel title="Campaign assets" note="Blocked assets fail a mandatory check and need an edit first">
              <Rows items={open} action={(id) => <ButtonLink small to={`/campaigns/${id}/creative`}>Review assets</ButtonLink>}
                detail={(c) => <ApprovalTracker progress={c.approvals} />} />
            </Panel>
          )}
          {ready.length > 0 && (
            <Panel title="Ready to launch" note="Every asset is approved">
              <Rows items={ready} action={(id) => <ButtonLink small variant="primary" to={`/campaigns/${id}/launch`}>Open launch center</ButtonLink>}
                detail={(c) => <p className="text-[13px] text-ink-2">{plural(c.approvals.total, 'asset')} approved</p>} />
            </Panel>
          )}
        </div>
      )}
    </>
  )
}

type Item = Awaited<ReturnType<typeof api.campaigns>>[number]

function Rows({ items, detail, action }: {
  items: Item[]
  detail: (item: Item) => React.ReactNode
  action: (id: string) => React.ReactNode
}) {
  return (
    <ul className="divide-y divide-line">
      {[...items].sort((a, b) => a.eventDate.localeCompare(b.eventDate)).map((c) => (
        <li key={c.id} className="grid items-center gap-4 py-4 first:pt-0 last:pb-0 md:grid-cols-[minmax(0,1fr)_240px_150px]">
          <div>
            <p className="text-sm font-medium">{c.title}</p>
            <p className="mt-1 flex flex-wrap items-center gap-2 text-[13px] text-ink-3">
              <HealthPill status={c.health} /> {eventDate(c.eventDate)}, {money(c.allocatedBudget)} allocated
            </p>
          </div>
          {detail(c)}
          <div className="md:text-right">{action(c.id)}</div>
        </li>
      ))}
    </ul>
  )
}
