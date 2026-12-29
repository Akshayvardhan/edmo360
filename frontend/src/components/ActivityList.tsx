import { Link } from 'react-router-dom'
import { ACTIONS, timeAgo, timestamp } from '../lib/format'
import type { AuditEntry } from '../lib/types'
import { cx } from './ui'

const markerColor = (action: string) =>
  action.endsWith('BLOCKED') ? 'bg-bad' : action.includes('APPROVED') || action.includes('LAUNCHED') ? 'bg-good' : 'bg-line-strong'

export function ActivityList({ entries, showCampaign = true, exactTimes }: {
  entries: AuditEntry[]
  showCampaign?: boolean
  exactTimes?: boolean
}) {
  return (
    <ol className="relative before:absolute before:top-3 before:bottom-3 before:left-[4px] before:w-px before:bg-line">
      {entries.map((entry) => (
        <li key={entry.id} className="relative py-2.5 pl-6 text-sm">
          <span className={cx('absolute top-[17px] left-0 size-[9px] rounded-full ring-2 ring-white', markerColor(entry.action))} aria-hidden />
          <div className="flex flex-wrap items-baseline justify-between gap-x-4">
            <p>
              <span className="font-medium">{ACTIONS[entry.action] ?? entry.action}</span>
              <span className="text-ink-2"> by {entry.userName}</span>
            </p>
            <time dateTime={entry.createdAt} title={timestamp(entry.createdAt)} className="text-[13px] text-ink-3">
              {exactTimes ? timestamp(entry.createdAt) : timeAgo(entry.createdAt)}
            </time>
          </div>
          {showCampaign && (
            <Link to={`/campaigns/${entry.campaignId}`} className="text-[13px] text-accent-deep hover:underline">{entry.campaignTitle}</Link>
          )}
          <p className="text-[13px] break-words text-ink-3">{entry.details}</p>
        </li>
      ))}
    </ol>
  )
}
