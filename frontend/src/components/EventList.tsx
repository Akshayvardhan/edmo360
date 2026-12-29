import { EVENT_TYPES, eventTime } from '../lib/format'
import type { UniversityEvent } from '../lib/types'

export function EventList({ events }: { events: UniversityEvent[] }) {
  if (events.length === 0) return <p className="text-sm text-ink-2">No events are scheduled.</p>
  return (
    <ul className="divide-y divide-line">
      {events.map((event) => {
        const day = new Date(`${event.eventDate}T12:00:00`)
        return (
          <li key={event.id} className="flex gap-4 py-3 first:pt-0 last:pb-0">
            <time dateTime={event.eventDate} className="w-10 shrink-0 text-center leading-none">
              <span className="block text-lg font-semibold tabular-nums">{day.getDate()}</span>
              <span className="mt-1 block text-xs text-ink-3">{day.toLocaleDateString('en-US', { month: 'short' })}</span>
            </time>
            <div className="min-w-0 text-sm">
              <p className="font-medium">{event.title}</p>
              <p className="text-[13px] text-ink-3">{EVENT_TYPES[event.eventType]} at {eventTime(event.eventTime)}, {event.location}</p>
            </div>
          </li>
        )
      })}
    </ul>
  )
}
