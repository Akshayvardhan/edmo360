import type { AssetType, CampaignStatus, EventType } from './types'

const wholeDollars = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 })
const cents = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })
const integers = new Intl.NumberFormat('en-US')

export const money = (amount: number) => (Number.isInteger(amount) ? wholeDollars : cents).format(amount)
export const count = (value: number) => integers.format(value)
export const percent = (value: number) => `${Math.round(value)}%`
export const plural = (n: number, one: string, many = `${one}s`) => `${count(n)} ${n === 1 ? one : many}`

/** Event dates have no time zone. Noon keeps them on the same day everywhere. */
const eventDay = (isoDate: string) => new Date(`${isoDate}T12:00:00`)

export const eventDate = (isoDate: string) =>
  eventDay(isoDate).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })
export const eventDateLong = (isoDate: string) =>
  eventDay(isoDate).toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric', year: 'numeric' })

export function eventTime(isoTime: string) {
  const [hours = 0, minutes = 0] = isoTime.split(':').map(Number)
  const clock = `${hours % 12 || 12}:${String(minutes).padStart(2, '0')}`
  return `${clock} ${hours < 12 ? 'AM' : 'PM'} ET`
}

export const timestamp = (iso: string) =>
  new Date(iso).toLocaleString('en-US', { month: 'short', day: 'numeric', year: 'numeric', hour: 'numeric', minute: '2-digit' })

export function timeAgo(iso: string, now = Date.now()) {
  const minutes = Math.max(0, Math.round((now - new Date(iso).getTime()) / 60_000))
  if (minutes < 1) return 'just now'
  if (minutes < 60) return `${minutes} min ago`
  const hours = Math.round(minutes / 60)
  if (hours < 24) return `${hours} h ago`
  return plural(Math.round(hours / 24), 'day') + ' ago'
}

export const EVENT_TYPES: Record<EventType, string> = {
  WEBINAR: 'Webinar',
  INFO_SESSION: 'Info session',
  WORKSHOP: 'Workshop',
  OPEN_HOUSE: 'Open house',
  CAMPUS_TOUR: 'Campus tour',
}

export const STATUSES: Record<CampaignStatus, string> = {
  PLANNING: 'Planning',
  IN_REVIEW: 'In review',
  LAUNCHED: 'Launched',
}

/** What each copy field is called on each kind of asset. */
export function fieldNames(type: AssetType, channel: string | null) {
  if (channel === 'EMAIL') return { headline: 'Subject line', primaryText: 'Email body', description: 'Preview text' }
  if (type === 'REGISTRATION_FORM') return { headline: 'Form title', primaryText: 'Note below the form', description: 'Introduction' }
  if (type === 'LANDING_PAGE') return { headline: 'Headline', primaryText: 'Event description', description: 'Introduction' }
  return { headline: 'Headline', primaryText: 'Primary text', description: 'Description' }
}

export const ACTIONS: Record<string, string> = {
  CAMPAIGN_CREATED: 'Created campaign',
  BRIEF_UPDATED: 'Updated brief',
  RECOMMENDATIONS_GENERATED: 'Generated recommendations',
  BUDGET_CHANGED: 'Changed budgets',
  CHANNELS_CHANGED: 'Changed channels',
  BUDGET_OPTIMIZED: 'Optimized allocation',
  PLAN_APPROVED: 'Approved plan',
  PLAN_REOPENED: 'Reopened plan',
  ASSETS_GENERATED: 'Generated assets',
  ASSET_EDITED: 'Edited asset',
  ASSET_REGENERATED: 'Regenerated asset',
  ASSET_APPROVED: 'Approved asset',
  ASSET_APPROVAL_BLOCKED: 'Asset approval blocked',
  LAUNCH_BLOCKED: 'Launch blocked',
  CAMPAIGN_LAUNCHED: 'Launched campaign',
}
