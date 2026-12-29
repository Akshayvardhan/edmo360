import { Link } from 'react-router-dom'
import { ApprovalTracker, StatusPill } from '../components/campaign-ui'
import { ButtonLink, EmptyState, ErrorState, Loading, PageHeader } from '../components/ui'
import { api } from '../lib/api'
import { eventDate } from '../lib/format'
import { useResource } from '../lib/useResource'

export default function StudioPage() {
  const { data, error, reload } = useResource(api.campaigns)
  if (error && !data) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />
  const campaigns = data.filter((c) => c.status !== 'PLANNING').sort((a, b) => a.status.localeCompare(b.status))

  return (
    <>
      <PageHeader title="Creative studio">Edit, preview and approve the ads, landing page and registration form of each campaign.</PageHeader>
      {campaigns.length === 0 ? (
        <EmptyState title="No assets to work on" action={<ButtonLink to="/campaigns" variant="primary">See campaigns</ButtonLink>}>
          Assets are drafted when you approve a campaign plan.
        </EmptyState>
      ) : (
        <ul className="divide-y divide-line rounded-lg border border-line">
          {campaigns.map((c) => (
            <li key={c.id} className="grid items-center gap-4 p-5 md:grid-cols-[minmax(0,1fr)_260px_auto]">
              <div>
                <Link to={`/campaigns/${c.id}/creative`} className="font-medium hover:text-accent-deep">{c.title}</Link>
                <p className="mt-1 flex flex-wrap items-center gap-2 text-[13px] text-ink-3">
                  <StatusPill status={c.status} /> {c.program}, {eventDate(c.eventDate)}
                </p>
              </div>
              <ApprovalTracker progress={c.approvals} />
              <ButtonLink to={`/campaigns/${c.id}/creative`} small>{c.status === 'LAUNCHED' ? 'View assets' : 'Open studio'}</ButtonLink>
            </li>
          ))}
        </ul>
      )}
    </>
  )
}
