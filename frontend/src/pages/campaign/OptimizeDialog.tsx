import { useCallback, useState } from 'react'
import { ChannelName, GoalRunway } from '../../components/campaign-ui'
import { Button, Dialog, Loading } from '../../components/ui'
import { api, messageOf } from '../../lib/api'
import { count, money } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { useCampaign } from './CampaignLayout'

export function OptimizeDialog({ onClose }: { onClose: () => void }) {
  const { campaign, run } = useCampaign()
  const [busy, setBusy] = useState(false)
  const load = useCallback(() => api.previewOptimization(campaign.id), [campaign.id])
  const { data, error } = useResource(load)
  const goal = campaign.brief.registrationGoal
  const unchanged = data?.changes.every((change) => change.budgetBefore === change.budgetAfter)

  async function apply() {
    setBusy(true)
    if (await run(() => api.applyOptimization(campaign.id), 'Allocation applied')) onClose()
    else setBusy(false)
  }

  return (
    <Dialog open wide onClose={onClose} title="Optimize allocation" footer={
      <>
        <Button onClick={onClose}>Keep current budgets</Button>
        <Button variant="primary" busy={busy} disabled={!data || unchanged} onClick={apply}>Apply allocation</Button>
      </>
    }>
      {error ? <p role="alert" className="text-sm text-bad">{messageOf(error)}</p> : !data ? <Loading rows={2} /> : (
        <div className="space-y-5 text-sm">
          <p>
            {unchanged ? 'The current budgets already match the optimized allocation.' : (
              <>Estimated registrations go from <strong>{count(data.registrationsBefore)}</strong> to <strong>{count(data.registrationsAfter)}</strong>,
                with spend of {money(data.spendBefore)} before and {money(data.spendAfter)} after.</>
            )}
          </p>
          <div className="space-y-3">
            {([['Before', 'registrationsBefore'], ['After', 'registrationsAfter']] as const).map(([label, key]) => (
              <div key={label} className="grid grid-cols-[52px_1fr] items-end gap-3">
                <span className="pb-1 text-ink-2">{label}</span>
                <GoalRunway goal={goal} channels={data.changes.map((change) => ({ channel: change.channel, registrations: change[key] }))} />
              </div>
            ))}
          </div>
          <div className="overflow-x-auto">
            <table className="w-full min-w-[560px]">
              <thead className="border-b border-line text-left text-[13px] text-ink-2">
                <tr><th scope="col" className="py-2 font-medium">Channel</th><th scope="col" className="py-2 text-right font-medium">Before</th>
                  <th scope="col" className="py-2 pl-4 text-right font-medium">After</th><th scope="col" className="py-2 pl-6 font-medium">Reason</th></tr>
              </thead>
              <tbody className="divide-y divide-line">
                {data.changes.map((change) => (
                  <tr key={change.channel}>
                    <td className="py-2.5 pr-3 whitespace-nowrap"><ChannelName channel={change.channel} small /></td>
                    <td className="text-right text-ink-2 tabular-nums">{money(change.budgetBefore)}</td>
                    <td className="pl-4 text-right font-medium tabular-nums">{money(change.budgetAfter)}</td>
                    <td className="py-2.5 pl-6 text-[13px] text-ink-2">{change.reason}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div>
            <p className="font-medium">How this works</p>
            <ul className="mt-1 list-disc space-y-1 pl-4 text-ink-2">{data.explanation.map((line) => <li key={line}>{line}</li>)}</ul>
          </div>
        </div>
      )}
    </Dialog>
  )
}
