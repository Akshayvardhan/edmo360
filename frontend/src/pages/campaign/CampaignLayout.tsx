import { useCallback, useMemo } from 'react'
import { Navigate, NavLink, Outlet, useOutletContext, useParams, useLocation, Link } from 'react-router-dom'
import { HealthPill, StatusPill } from '../../components/campaign-ui'
import { useToast } from '../../components/Toasts'
import { cx, ErrorState, Loading } from '../../components/ui'
import { api } from '../../lib/api'
import { EVENT_TYPES, eventDate, eventTime } from '../../lib/format'
import type { Campaign } from '../../lib/types'
import { useResource } from '../../lib/useResource'

export interface CampaignContext {
  campaign: Campaign
  setCampaign: (campaign: Campaign) => void
  /** Runs an action, stores the campaign it returns and reports problems. Resolves to false when it failed. */
  run: (action: () => Promise<Campaign>, success?: string) => Promise<boolean>
}

export const useCampaign = () => useOutletContext<CampaignContext>()

const TABS = [
  { path: 'plan', label: 'Plan' },
  { path: 'approval', label: 'Plan approval' },
  { path: 'creative', label: 'Creative' },
  { path: 'launch', label: 'Launch' },
  { path: 'history', label: 'History' },
]

const HOME = { PLANNING: 'plan', IN_REVIEW: 'creative', LAUNCHED: 'launch' } as const

export default function CampaignLayout() {
  const { id = '' } = useParams()
  const { pathname } = useLocation()
  const toast = useToast()
  const load = useCallback(() => api.campaign(id), [id])
  const { data: campaign, setData: setCampaign, error, reload } = useResource(load)

  const context = useMemo<CampaignContext | null>(() => campaign && {
    campaign,
    setCampaign,
    async run(action, success) {
      try {
        setCampaign(await action())
        if (success) toast.success(success)
        return true
      } catch (reason) {
        toast.error(reason)
        return false
      }
    },
  }, [campaign, setCampaign, toast])

  if (error && !campaign) return <ErrorState error={error} onRetry={reload} />
  if (!context || !campaign || campaign.id !== id) return <Loading />
  if (pathname.replace(/\/$/, '') === `/campaigns/${id}`) return <Navigate to={HOME[campaign.status]} replace />

  return (
    <>
      <header>
        <Link to="/campaigns" className="text-[13px] text-ink-3 hover:text-ink">Campaigns</Link>
        <div className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-2">
          <h1 className="text-[22px] leading-tight">{campaign.title}</h1>
          <StatusPill status={campaign.status} />
          <HealthPill status={campaign.health.status} />
        </div>
        <p className="mt-1.5 text-sm text-ink-2">
          {campaign.brief.program}, {EVENT_TYPES[campaign.brief.eventType].toLowerCase()} on {eventDate(campaign.brief.eventDate)} at {eventTime(campaign.brief.eventTime)}
        </p>
      </header>
      <nav aria-label="Campaign" className="mt-5 mb-6 flex gap-6 overflow-x-auto border-b border-line">
        {TABS.map((tab) => (
          <NavLink key={tab.path} to={tab.path}
            className={({ isActive }) => cx('-mb-px border-b-2 py-2.5 text-sm font-medium whitespace-nowrap',
              isActive ? 'border-accent text-ink' : 'border-transparent text-ink-3 hover:text-ink')}>
            {tab.label}
          </NavLink>
        ))}
      </nav>
      <Outlet context={context} />
    </>
  )
}
