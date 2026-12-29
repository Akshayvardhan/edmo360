import { ChannelName } from '../components/campaign-ui'
import { ROLE_NAMES } from '../components/Shell'
import { ErrorState, Loading, PageHeader, Panel, Pill } from '../components/ui'
import { api } from '../lib/api'
import { useAuth } from '../lib/auth'
import { CHANNEL_ORDER } from '../lib/channels'
import { EVENT_TYPES, money, percent } from '../lib/format'
import type { EventType } from '../lib/types'
import { useResource } from '../lib/useResource'

export default function SettingsPage() {
  const { user } = useAuth()
  const { data, error, reload } = useResource(api.reference)
  if (error && !data) return <ErrorState error={error} onRetry={reload} />
  if (!data || !user) return <Loading />
  const { planning, compliance } = data

  return (
    <>
      <PageHeader title="Settings">The rules and assumptions behind plans and checks. They are read-only here: an administrator changes them in the server configuration.</PageHeader>
      <div className="space-y-5">
        <div className="grid gap-5 md:grid-cols-2">
          <Panel title="Your account">
            <dl className="grid grid-cols-[80px_1fr] gap-y-2 text-sm">
              <dt className="text-ink-3">Name</dt><dd>{user.name}</dd>
              <dt className="text-ink-3">Email</dt><dd>{user.email}</dd>
              <dt className="text-ink-3">Role</dt><dd>{ROLE_NAMES[user.role]}</dd>
            </dl>
          </Panel>
          <Panel title="Copy generation" action={<Pill tone={data.aiEnabled ? 'accent' : 'neutral'}>{data.aiEnabled ? 'AI model' : 'Templates'}</Pill>}>
            <p className="text-sm text-ink-2">
              {data.aiEnabled
                ? 'Drafts come from the configured language model. If it is unavailable or its copy fails a check, templates are used instead.'
                : 'Drafts come from built-in templates, which work without an internet connection. Set LLM_API_KEY on the server to use a language model.'}
            </p>
          </Panel>
        </div>
        <Panel title="Planning assumptions" note="Illustrative values for estimates. Replace them with your own results before real use.">
          <div className="overflow-x-auto">
            <table className="w-full min-w-[680px] text-sm">
              <thead className="border-b border-line text-left text-[13px] text-ink-2">
                <tr>
                  <th scope="col" className="py-2 font-medium">Channel</th>
                  <th scope="col" className="py-2 pr-6 text-right font-medium">Cost per registration</th>
                  <th scope="col" className="py-2 pr-6 text-right font-medium">Budget ceiling</th>
                  <th scope="col" className="py-2 font-medium">Basis</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {planning.channels.map((c) => (
                  <tr key={c.channel}>
                    <td className="py-2.5 pr-4 whitespace-nowrap"><ChannelName channel={c.channel} small /></td>
                    <td className="pr-6 text-right tabular-nums">{money(c.costPerRegistration)}</td>
                    <td className="pr-6 text-right tabular-nums">{percent(c.maximumShare * 100)}</td>
                    <td className="py-2.5 text-[13px] text-ink-2">{c.basis}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="mt-4 text-[13px] text-ink-2">
            Event type multiplies the cost: {(Object.keys(EVENT_TYPES) as EventType[]).map((type) =>
              `${EVENT_TYPES[type].toLowerCase()} ×${planning.eventCostMultipliers[type]}`).join(', ')}.
          </p>
        </Panel>
        <Panel title="Compliance rules" note="Checked while you edit, and again by the server at approval and launch">
          <div className="overflow-x-auto">
            <table className="w-full min-w-[560px] text-sm">
              <thead className="border-b border-line text-[13px] text-ink-2">
                <tr>
                  <th scope="col" className="py-2 text-left font-medium">Character limits</th>
                  {['Headline', 'Primary text', 'Description', 'Call to action'].map((h) => <th key={h} scope="col" className="py-2 pl-4 text-right font-medium">{h}</th>)}
                </tr>
              </thead>
              <tbody className="divide-y divide-line tabular-nums">
                {CHANNEL_ORDER.map((channel) => {
                  const limits = compliance.limits[channel]
                  return limits && (
                    <tr key={channel}>
                      <td className="py-2.5"><ChannelName channel={channel} small /></td>
                      {[limits.headline, limits.primaryText, limits.description, limits.callToAction].map((n, i) => <td key={i} className="text-right">{n}</td>)}
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
          <ul className="mt-5 grid gap-4 text-sm md:grid-cols-2">
            {compliance.claims.map((rule) => (
              <li key={rule.code}>
                <p className="font-medium">{rule.label}</p>
                <p className="mt-0.5 text-[13px] text-ink-2">{rule.message}</p>
              </li>
            ))}
            <li>
              <p className="font-medium">Email consent</p>
              <p className="mt-0.5 text-[13px] text-ink-2">Every registration form needs a required consent checkbox.</p>
            </li>
          </ul>
        </Panel>
      </div>
    </>
  )
}
