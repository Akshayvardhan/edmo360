import { FileText, LayoutTemplate } from 'lucide-react'
import { useCallback, useState } from 'react'
import { useBeforeUnload } from 'react-router-dom'
import { ApprovalTracker, ReviewPill } from '../../components/campaign-ui'
import { Button, ButtonLink, cx, Dialog, EmptyState, ErrorState, Loading } from '../../components/ui'
import { api } from '../../lib/api'
import { CHANNELS } from '../../lib/channels'
import type { Asset } from '../../lib/types'
import { useResource } from '../../lib/useResource'
import { AssetEditor } from './AssetEditor'
import { useCampaign } from './CampaignLayout'

export default function CreativeTab() {
  const { campaign } = useCampaign()
  const reference = useResource(api.reference)
  const [selectedId, setSelectedId] = useState<string | null>(null)
  const [unsaved, setUnsaved] = useState(false)
  const [leavingTo, setLeavingTo] = useState<string | null>(null)
  useBeforeUnload(useCallback((event) => { if (unsaved) event.preventDefault() }, [unsaved]))

  if (campaign.status === 'PLANNING') {
    return <EmptyState title="Approve the plan first" action={<ButtonLink to="../approval" variant="primary">Go to plan approval</ButtonLink>}>
      {campaign.assets.length > 0 ? 'The plan was reopened. Your drafts are kept and come back when you approve it again.' : 'Copy, a landing page and a registration form are drafted once channels and budgets are approved.'}
    </EmptyState>
  }
  if (reference.error && !reference.data) return <ErrorState error={reference.error} onRetry={reference.reload} />
  if (!reference.data) return <Loading />

  const asset = campaign.assets.find((item) => item.id === selectedId)
    ?? campaign.assets.find((item) => campaign.status === 'IN_REVIEW' && item.state !== 'APPROVED') ?? campaign.assets[0]
  if (!asset) return null
  const select = (id: string) => (unsaved && id !== asset.id ? setLeavingTo(id) : setSelectedId(id))

  return (
    <div className="grid items-start gap-6 lg:grid-cols-[232px_minmax(0,1fr)]">
      <div className="min-w-0 lg:sticky lg:top-8">
        <ApprovalTracker progress={campaign.approvals} />
        <ul aria-label="Assets" className="mt-4 flex gap-1 overflow-x-auto pb-1 lg:flex-col lg:overflow-visible">
          {campaign.assets.map((item) => (
            <li key={item.id} className="shrink-0">
              <button type="button" onClick={() => select(item.id)} aria-current={item.id === asset.id || undefined}
                className={cx('flex w-full items-center gap-2 rounded-md px-2.5 py-2 text-left text-sm', item.id === asset.id ? 'bg-accent-wash font-medium' : 'hover:bg-wash')}>
                <AssetIcon asset={item} />
                <span className="mr-auto">{item.name}</span>
                <ReviewPill state={item.state} />
              </button>
            </li>
          ))}
        </ul>
        {campaign.readiness.ready && campaign.status === 'IN_REVIEW' && (
          <div className="mt-4"><ButtonLink to="../launch" variant="primary">Go to launch</ButtonLink></div>
        )}
      </div>
      <AssetEditor key={`${asset.id}-${asset.revision}`} asset={asset} rules={reference.data.compliance} onUnsavedChange={setUnsaved}
        onApproved={() => setSelectedId(null)} onKeepOpen={() => setSelectedId(asset.id)} />
      <Dialog open={leavingTo !== null} onClose={() => setLeavingTo(null)} title="Discard your changes?" footer={
        <>
          <Button onClick={() => setLeavingTo(null)}>Keep editing</Button>
          <Button variant="danger" onClick={() => { setSelectedId(leavingTo); setLeavingTo(null); setUnsaved(false) }}>Discard changes</Button>
        </>
      }>
        <p className="text-sm text-ink-2">You have unsaved changes to the {asset.name}.</p>
      </Dialog>
    </div>
  )
}

function AssetIcon({ asset }: { asset: Asset }) {
  const Icon = asset.channel ? CHANNELS[asset.channel].icon : asset.type === 'LANDING_PAGE' ? LayoutTemplate : FileText
  return <Icon size={15} className="shrink-0 text-ink-3" aria-hidden />
}
