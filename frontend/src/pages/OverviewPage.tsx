import { Plus } from 'lucide-react'
import { Link } from 'react-router-dom'
import { ActivityList } from '../components/ActivityList'
import { ESTIMATE_NOTE } from '../components/campaign-ui'
import { GoalChart } from '../components/charts'
import { EventList } from '../components/EventList'
import { ButtonLink, EmptyState, ErrorState, Loading, PageHeader, Panel } from '../components/ui'
import { api } from '../lib/api'
import { useAuth } from '../lib/auth'
import { count, money, STATUSES } from '../lib/format'
import type { CampaignStatus, Dashboard } from '../lib/types'
import { useResource } from '../lib/useResource'

export default function OverviewPage() {
  const { user } = useAuth()
  const { data, error, reload } = useResource(api.dashboard)
  if (error && !data) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />

  const create = <ButtonLink to="/planner" variant="primary" icon={Plus}>Create campaign</ButtonLink>
  return (
    <>
      <PageHeader title={`Welcome back, ${user?.name.split(' ')[0]}`} actions={create}>
        {data.pendingApprovals > 0
          ? <>{count(data.pendingApprovals)} {data.pendingApprovals === 1 ? 'item is' : 'items are'} waiting for a decision. <Link to="/approvals" className="font-medium text-accent-deep hover:underline">Review approvals</Link></>
          : 'Nothing is waiting for your approval.'}
      </PageHeader>
      <Totals data={data} />
      {data.campaigns.length === 0 ? (
        <EmptyState title="No campaigns yet" action={create}>Describe an event and get a channel plan with budgets and estimates.</EmptyState>
      ) : (
        <div className="grid gap-5 xl:grid-cols-[minmax(0,1.65fr)_minmax(0,1fr)]">
          <div className="space-y-5">
            <Panel title="Campaign performance" note={ESTIMATE_NOTE} action={<Link to="/analytics" className="text-sm whitespace-nowrap text-accent-deep hover:underline">See analytics</Link>}>
              <GoalChart campaigns={data.campaigns.slice(0, 6)} />
            </Panel>
            <Panel title="Recent activity" action={<Link to="/activity" className="text-sm whitespace-nowrap text-accent-deep hover:underline">See all</Link>}>
              <ActivityList entries={data.recentActivity} />
            </Panel>
          </div>
          <div className="space-y-5">
            <Panel title="Campaigns by status"><StatusBreakdown counts={data.statusCounts} /></Panel>
            <Panel title="Upcoming university events"><EventList events={data.upcomingEvents.slice(0, 6)} /></Panel>
          </div>
        </div>
      )}
    </>
  )
}

function Totals({ data }: { data: Dashboard }) {
  const totals = [
    ['Total campaigns', count(data.totalCampaigns)],
    ['Active campaigns', count(data.activeCampaigns)],
    ['Pending approvals', count(data.pendingApprovals)],
    ['Estimated registrations', count(data.estimatedRegistrations)],
    ['Allocated budget', money(data.allocatedBudget)],
  ]
  return (
    <dl className="mb-5 grid grid-cols-2 gap-px overflow-hidden rounded-lg border border-line bg-line sm:grid-cols-3 xl:grid-cols-5">
      {totals.map(([label, value]) => (
        <div key={label} className="flex flex-col-reverse justify-end bg-white px-5 py-4 last:col-span-2 xl:last:col-span-1">
          <dt className="mt-0.5 text-[13px] text-ink-3">{label}</dt>
          <dd className="text-2xl font-semibold tracking-tight">{value}</dd>
        </div>
      ))}
    </dl>
  )
}

function StatusBreakdown({ counts }: { counts: Record<CampaignStatus, number> }) {
  const colors: Record<CampaignStatus, string> = { PLANNING: '#c9cddc', IN_REVIEW: '#4f46e5', LAUNCHED: '#137a4b' }
  const statuses = Object.keys(colors) as CampaignStatus[]
  return (
    <>
      <div className="flex h-3 gap-0.5 overflow-hidden rounded-[4px]" aria-hidden>
        {statuses.filter((s) => counts[s] > 0).map((s) => <div key={s} style={{ flexGrow: counts[s], background: colors[s] }} />)}
      </div>
      <ul className="mt-3 divide-y divide-line text-sm">
        {statuses.map((s) => (
          <li key={s}>
            <Link to={`/campaigns?status=${s}`} className="flex items-center gap-2 py-2 hover:text-accent-deep">
              <span className="size-2.5 rounded-sm" style={{ background: colors[s] }} aria-hidden />
              {STATUSES[s]}
              <span className="ml-auto font-medium tabular-nums">{counts[s]}</span>
            </Link>
          </li>
        ))}
      </ul>
    </>
  )
}
