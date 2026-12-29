import { useCallback, useState } from 'react'
import { ActivityList } from '../../components/ActivityList'
import { Button, ErrorState, Loading, Panel } from '../../components/ui'
import { api } from '../../lib/api'
import { plural } from '../../lib/format'
import { useResource } from '../../lib/useResource'
import { useCampaign } from './CampaignLayout'

export default function HistoryTab() {
  const { campaign } = useCampaign()
  const [page, setPage] = useState(0)
  const load = useCallback(() => api.audit({ campaignId: campaign.id, page }), [campaign.id, page])
  const { data, error, reload } = useResource(load)
  if (error && !data) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />
  return (
    <Panel title="Campaign history" note={plural(data.totalEntries, 'entry', 'entries')}>
      <ActivityList entries={data.entries} showCampaign={false} exactTimes />
      {data.totalPages > 1 && (
        <div className="mt-4 flex justify-end gap-2">
          <Button small disabled={page === 0} onClick={() => setPage(page - 1)}>Newer</Button>
          <Button small disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Older</Button>
        </div>
      )}
    </Panel>
  )
}
