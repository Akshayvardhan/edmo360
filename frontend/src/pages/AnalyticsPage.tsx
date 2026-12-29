import { ChannelName, ESTIMATE_NOTE } from '../components/campaign-ui'
import { ChannelChart, GoalChart } from '../components/charts'
import { ButtonLink, EmptyState, ErrorState, Loading, PageHeader, Panel } from '../components/ui'
import { api } from '../lib/api'
import { count, money } from '../lib/format'
import { useResource } from '../lib/useResource'

export default function AnalyticsPage() {
  const { data, error, reload } = useResource(api.dashboard)
  if (error && !data) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />
  const used = data.channels.filter((c) => c.campaigns > 0)

  return (
    <>
      <PageHeader title="Analytics">Planned spend and estimated registrations across all campaigns. {ESTIMATE_NOTE} Launches are simulated, so there are no measured results.</PageHeader>
      {used.length === 0 ? (
        <EmptyState title="Nothing to analyze yet" action={<ButtonLink to="/planner" variant="primary">Create campaign</ButtonLink>}>Create a campaign to compare channels.</EmptyState>
      ) : (
        <div className="grid gap-5 lg:grid-cols-2">
          <Panel title="Estimated registrations by channel"><ChannelChart channels={used} measure="estimatedRegistrations" /></Panel>
          <Panel title="Allocated budget by channel"><ChannelChart channels={used} measure="budget" /></Panel>
          <Panel title="Estimate against goal" className="lg:col-span-2"><GoalChart campaigns={data.campaigns.slice(0, 10)} /></Panel>
          <Panel title="Channel efficiency" note="Cost per registration blends the costs of each campaign's event type and audience" className="lg:col-span-2">
            <div className="overflow-x-auto">
              <table className="w-full min-w-[560px] text-sm">
                <thead className="border-b border-line text-[13px] text-ink-2">
                  <tr>
                    <th scope="col" className="py-2 text-left font-medium">Channel</th>
                    {['Campaigns', 'Budget', 'Est. registrations', 'Cost per registration'].map((h) => <th key={h} scope="col" className="py-2 pl-4 text-right font-medium">{h}</th>)}
                  </tr>
                </thead>
                <tbody className="divide-y divide-line tabular-nums">
                  {used.map((c) => (
                    <tr key={c.channel}>
                      <td className="py-2.5"><ChannelName channel={c.channel} small /></td>
                      <td className="text-right">{c.campaigns}</td>
                      <td className="text-right">{money(c.budget)}</td>
                      <td className="text-right">{count(c.estimatedRegistrations)}</td>
                      <td className="text-right">{c.estimatedRegistrations > 0 ? money(Math.round((c.budget / c.estimatedRegistrations) * 100) / 100) : 'None'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Panel>
        </div>
      )}
    </>
  )
}
