import { EventList } from '../components/EventList'
import { ErrorState, Loading, PageHeader, Panel } from '../components/ui'
import { api } from '../lib/api'
import { useResource } from '../lib/useResource'

/** The Admissions Advisor's home page. It holds no campaign data. */
export default function EventsPage() {
  const { data, error, reload } = useResource(api.events)
  if (error && !data) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />
  return (
    <div className="max-w-2xl">
      <PageHeader title="Upcoming events">What prospective students can attend next. Campaign planning is handled by the marketing team.</PageHeader>
      <Panel><EventList events={data} /></Panel>
    </div>
  )
}
