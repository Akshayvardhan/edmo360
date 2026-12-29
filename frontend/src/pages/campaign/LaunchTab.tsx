import { CheckCircle2, Circle, FlaskConical, Rocket } from 'lucide-react'
import { useState } from 'react'
import { AssetPreview } from '../../components/AssetPreview'
import { ChannelName, GoalRunway, ReviewPill } from '../../components/campaign-ui'
import { Button, ButtonLink, Dialog, Notice, Panel } from '../../components/ui'
import { api } from '../../lib/api'
import { byChannelOrder } from '../../lib/channels'
import { count, money, plural, timestamp } from '../../lib/format'
import type { Campaign } from '../../lib/types'
import { useCampaign } from './CampaignLayout'

export default function LaunchTab() {
  const { campaign, run } = useCampaign()
  const [confirming, setConfirming] = useState(false)
  const [busy, setBusy] = useState(false)
  const { readiness, launch, plan } = campaign
  const selected = byChannelOrder(plan.channels.filter((channel) => channel.selected))

  return (
    <div className="space-y-5">
      <Notice tone="accent" icon={FlaskConical} title="Launches are simulated">No ads are bought or published, and nothing is sent to an advertising platform.</Notice>
      {launch ? <LaunchReport launch={launch} goal={campaign.brief.registrationGoal} /> : (
        <Panel title="Launch readiness" note="The server checks every condition again when you launch">
          <ul className="divide-y divide-line">
            {readiness.requirements.map((requirement) => (
              <li key={requirement.code} className="flex items-center gap-3 py-3 text-sm first:pt-0">
                {requirement.met ? <CheckCircle2 size={18} className="shrink-0 text-good" aria-label="Done" /> : <Circle size={18} className="shrink-0 text-ink-3" aria-label="Not done" />}
                <div className="min-w-0 flex-1">
                  <p className="font-medium">{requirement.label}</p>
                  <p className="text-[13px] text-ink-2">{requirement.detail}</p>
                </div>
                {!requirement.met && <FixLink code={requirement.code} planning={campaign.status === 'PLANNING'} />}
              </li>
            ))}
          </ul>
          <div className="mt-2 flex flex-wrap items-center justify-between gap-3 border-t border-line pt-5">
            <p className="text-sm text-ink-2">{readiness.ready ? 'Everything is in place.' : 'Complete every condition to launch.'}</p>
            <Button variant="primary" icon={Rocket} disabled={!readiness.ready} onClick={() => setConfirming(true)}>Launch campaign</Button>
          </div>
        </Panel>
      )}

      {campaign.status !== 'PLANNING' && (
        <Panel title={launch ? 'What went live' : 'Preview before launch'} note="Every asset as a prospect would see it">
          <AssetGallery campaign={campaign} />
        </Panel>
      )}

      <Dialog open={confirming} onClose={() => setConfirming(false)} title="Launch this campaign?" footer={
        <>
          <Button onClick={() => setConfirming(false)}>Cancel</Button>
          <Button variant="primary" icon={Rocket} busy={busy} onClick={async () => {
            setBusy(true)
            await run(() => api.launch(campaign.id), 'Campaign launched (simulated)')
            setBusy(false)
            setConfirming(false)
          }}>Launch campaign</Button>
        </>
      }>
        <div className="space-y-4 text-sm">
          <ul className="divide-y divide-line border-y border-line">
            {selected.map((channel) => (
              <li key={channel.channel} className="flex items-center justify-between py-2">
                <ChannelName channel={channel.channel} small /><span className="tabular-nums">{money(channel.budget)}</span>
              </li>
            ))}
          </ul>
          <dl className="grid grid-cols-[1fr_auto] gap-y-1.5 tabular-nums">
            <dt className="text-ink-2">Allocated budget</dt><dd className="text-right font-medium">{money(plan.summary.selectedBudget)}</dd>
            <dt className="text-ink-2">Estimated registrations</dt><dd className="text-right font-medium">{count(plan.summary.estimatedRegistrations)}</dd>
            <dt className="text-ink-2">Approved assets</dt><dd className="text-right font-medium">{campaign.approvals.approved} of {campaign.approvals.total}</dd>
          </dl>
          <p className="text-ink-2">After launch the campaign can no longer be changed. This is a simulation: no real ads are published.</p>
        </div>
      </Dialog>
    </div>
  )
}

function FixLink({ code, planning }: { code: string; planning: boolean }) {
  if (code === 'EVENT_UPCOMING') return null
  return planning
    ? code === 'PLAN_APPROVED' ? <ButtonLink small to="../approval">Review plan</ButtonLink> : null
    : <ButtonLink small to="../creative">Open creative</ButtonLink>
}

function LaunchReport({ launch, goal }: { launch: NonNullable<Campaign['launch']>; goal: number }) {
  const channels = byChannelOrder(launch.channels)
  return (
    <Panel title="Launched" note={`${timestamp(launch.launchedAt)} by ${launch.launchedBy}`}>
      <GoalRunway goal={goal} channels={channels.map((c) => ({ channel: c.channel, registrations: c.estimatedRegistrations }))} />
      <table className="mt-5 w-full text-sm">
        <thead className="border-b border-line text-[13px] text-ink-2">
          <tr><th scope="col" className="py-2 text-left font-medium">{plural(channels.length, 'channel')}</th><th scope="col" className="py-2 text-right font-medium">Budget</th><th scope="col" className="py-2 text-right font-medium">Est. registrations</th></tr>
        </thead>
        <tbody className="divide-y divide-line tabular-nums">
          {channels.map((c) => (
            <tr key={c.channel}><td className="py-2.5"><ChannelName channel={c.channel} small /></td><td className="text-right">{money(c.budget)}</td><td className="text-right">{count(c.estimatedRegistrations)}</td></tr>
          ))}
        </tbody>
        <tfoot className="border-t border-line-strong font-semibold tabular-nums">
          <tr><td className="py-3">Total</td><td className="text-right">{money(launch.totalBudget)}</td><td className="text-right">{count(launch.estimatedRegistrations)}</td></tr>
        </tfoot>
      </table>
    </Panel>
  )
}

function AssetGallery({ campaign }: { campaign: Campaign }) {
  const form = campaign.assets.find((asset) => asset.type === 'REGISTRATION_FORM')
  const ads = campaign.assets.filter((asset) => asset.type === 'AD')
  const landingPage = campaign.assets.find((asset) => asset.type === 'LANDING_PAGE')
  const heading = (asset: Campaign['assets'][number], note?: string) => (
    <div className="mb-3 flex items-center gap-2 text-sm font-medium">{asset.name}{note && <span className="font-normal text-ink-3">{note}</span>}<ReviewPill state={asset.state} /></div>
  )
  return (
    <div className="space-y-6">
      {/* Columns, not a grid: the previews have very different heights. */}
      <div className="gap-6 md:columns-2">
        {ads.map((asset) => (
          <div key={asset.id} className="mb-6 break-inside-avoid">
            {heading(asset)}
            <div className="rounded-md bg-wash p-4"><AssetPreview type={asset.type} channel={asset.channel} copy={asset} brief={campaign.brief} /></div>
          </div>
        ))}
      </div>
      {landingPage && (
        <div>
          {heading(landingPage, 'with the registration form')}
          <div className="rounded-md bg-wash p-3 sm:p-6"><AssetPreview type="LANDING_PAGE" channel={null} copy={landingPage} brief={campaign.brief} form={form} /></div>
        </div>
      )}
    </div>
  )
}
