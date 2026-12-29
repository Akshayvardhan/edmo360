import { useCallback, useState } from 'react'
import { ActivityList } from '../components/ActivityList'
import { Button, EmptyState, ErrorState, Field, Loading, PageHeader, Panel } from '../components/ui'
import { api } from '../lib/api'
import { ACTIONS, plural } from '../lib/format'
import { useResource } from '../lib/useResource'

const NO_FILTERS = { userId: '', action: '', from: '', to: '' }

/** Midnight in the viewer's time zone, which is also how the timestamps are shown. */
const startOfDay = (date: string, plusDays = 0) => {
  const [year = 0, month = 1, day = 1] = date.split('-').map(Number)
  return new Date(year, month - 1, day + plusDays).toISOString()
}

export default function ActivityPage() {
  const [filters, setFilters] = useState(NO_FILTERS)
  const [page, setPage] = useState(0)
  const users = useResource(api.auditUsers)
  const load = useCallback(() => api.audit({
    userId: filters.userId,
    action: filters.action,
    from: filters.from && startOfDay(filters.from),
    to: filters.to && startOfDay(filters.to, 1), // Includes the whole last day.
    page,
  }), [filters, page])
  const { data, error, reload } = useResource(load)

  const set = (name: keyof typeof NO_FILTERS) => (event: { target: { value: string } }) => {
    setFilters((previous) => ({ ...previous, [name]: event.target.value }))
    setPage(0)
  }
  const clear = () => { setFilters(NO_FILTERS); setPage(0) }
  const filtered = Object.values(filters).some(Boolean)

  return (
    <>
      <PageHeader title="Activity log">Every change, approval and launch, with who did it and when. Entries cannot be edited or deleted.</PageHeader>
      <div className="mb-5 grid items-end gap-3 sm:grid-cols-2 lg:grid-cols-[1fr_1fr_1fr_1fr_auto]">
        <Field label="User">{(control) => (
          <select {...control} value={filters.userId} onChange={set('userId')}>
            <option value="">Everyone</option>
            {users.data?.map((user) => <option key={user.id} value={user.id}>{user.name}</option>)}
          </select>
        )}</Field>
        <Field label="Action">{(control) => (
          <select {...control} value={filters.action} onChange={set('action')}>
            <option value="">All actions</option>
            {Object.entries(ACTIONS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        )}</Field>
        <Field label="From">{(control) => <input {...control} type="date" value={filters.from} max={filters.to || undefined} onChange={set('from')} />}</Field>
        <Field label="To">{(control) => <input {...control} type="date" value={filters.to} min={filters.from || undefined} onChange={set('to')} />}</Field>
        <Button variant="quiet" onClick={clear} disabled={!filtered}>Clear filters</Button>
      </div>
      {error && !data ? <ErrorState error={error} onRetry={reload} /> : !data ? <Loading /> : data.entries.length === 0 ? (
        <EmptyState title="No activity found" action={filtered && <Button onClick={clear}>Clear filters</Button>}>
          {filtered ? 'No entries match these filters.' : 'Actions appear here as people work on campaigns.'}
        </EmptyState>
      ) : (
        <Panel>
          <ActivityList entries={data.entries} exactTimes />
          <div className="mt-4 flex items-center justify-between border-t border-line pt-4 text-sm text-ink-2">
            <p>{plural(data.totalEntries, 'entry', 'entries')}, page {data.page + 1} of {data.totalPages}</p>
            <div className="flex gap-2">
              <Button small disabled={page === 0} onClick={() => setPage(page - 1)}>Newer</Button>
              <Button small disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Older</Button>
            </div>
          </div>
        </Panel>
      )}
    </>
  )
}
