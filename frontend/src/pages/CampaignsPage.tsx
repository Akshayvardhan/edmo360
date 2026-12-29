import { Plus, Search } from 'lucide-react'
import { useState } from 'react'
import { useNavigate, useSearchParams, Link } from 'react-router-dom'
import { GoalMeter, HealthPill, StatusPill } from '../components/campaign-ui'
import { Button, ButtonLink, cx, EmptyState, ErrorState, inputStyle, Loading, PageHeader } from '../components/ui'
import { api } from '../lib/api'
import { EVENT_TYPES, eventDate, money, STATUSES, timeAgo } from '../lib/format'
import type { CampaignStatus } from '../lib/types'
import { useResource } from '../lib/useResource'

export default function CampaignsPage() {
  const { data, error, reload } = useResource(api.campaigns)
  const [params, setParams] = useSearchParams()
  const [search, setSearch] = useState('')
  const navigate = useNavigate()
  const status = params.get('status') as CampaignStatus | null

  if (error && !data) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />

  const text = search.trim().toLowerCase()
  const visible = data.filter((c) => (!status || c.status === status)
    && (!text || `${c.title} ${c.program}`.toLowerCase().includes(text)))
  const create = <ButtonLink to="/planner" variant="primary" icon={Plus}>Create campaign</ButtonLink>
  const showAll = () => { setSearch(''); setParams({}) }

  return (
    <>
      <PageHeader title="Campaigns" actions={create} />
      {data.length === 0 ? (
        <EmptyState title="No campaigns yet" action={create}>Describe an event and get a channel plan with budgets and estimates.</EmptyState>
      ) : (
        <>
          <div className="mb-4 flex flex-wrap items-center gap-3">
            <div className="relative w-full sm:w-64">
              <Search size={15} className="absolute top-1/2 left-3 -translate-y-1/2 text-ink-3" aria-hidden />
              <input type="search" aria-label="Search campaigns" placeholder="Search by title or program" value={search}
                onChange={(e) => setSearch(e.target.value)} className={cx(inputStyle(), 'pl-9')} />
            </div>
            <div className="flex flex-wrap gap-1" role="group" aria-label="Filter by status">
              {[null, ...(Object.keys(STATUSES) as CampaignStatus[])].map((value) => (
                <button key={value ?? 'all'} type="button" aria-pressed={status === value} onClick={() => setParams(value ? { status: value } : {})}
                  className={cx('rounded-md px-3 py-1.5 text-sm font-medium', status === value ? 'bg-ink text-white' : 'text-ink-2 hover:bg-wash')}>
                  {value ? STATUSES[value] : 'All'}
                </button>
              ))}
            </div>
          </div>
          {visible.length === 0 ? (
            <EmptyState title="No campaigns match" action={<Button onClick={showAll}>Show all campaigns</Button>}>Try another search or status.</EmptyState>
          ) : (
            <div className="overflow-x-auto rounded-lg border border-line">
              <table className="w-full min-w-[860px] text-left text-sm">
                <thead className="border-b border-line bg-wash text-[13px] text-ink-2">
                  <tr>{['Campaign', 'Event date', 'Status', 'Health', 'Estimated registrations', 'Allocated', 'Updated'].map((h) => (
                    <th key={h} scope="col" className={cx('px-4 py-2.5 font-medium', h === 'Allocated' && 'text-right')}>{h}</th>
                  ))}</tr>
                </thead>
                <tbody className="divide-y divide-line">
                  {visible.map((c) => (
                    <tr key={c.id} onClick={() => navigate(`/campaigns/${c.id}`)} className="cursor-pointer hover:bg-wash">
                      <td className="px-4 py-3.5">
                        <Link to={`/campaigns/${c.id}`} onClick={(e) => e.stopPropagation()} className="font-medium">{c.title}</Link>
                        <p className="text-[13px] text-ink-3">{c.program}, {EVENT_TYPES[c.eventType].toLowerCase()}</p>
                      </td>
                      <td className="px-4 whitespace-nowrap">{eventDate(c.eventDate)}</td>
                      <td className="px-4"><StatusPill status={c.status} /></td>
                      <td className="px-4"><HealthPill status={c.health} /></td>
                      <td className="px-4"><GoalMeter value={c.estimatedRegistrations} goal={c.registrationGoal} /></td>
                      <td className="px-4 text-right whitespace-nowrap tabular-nums">{money(c.allocatedBudget)}</td>
                      <td className="px-4 whitespace-nowrap text-ink-3">{timeAgo(c.updatedAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </>
  )
}
