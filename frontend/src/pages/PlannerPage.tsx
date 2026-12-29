import { Link, useNavigate } from 'react-router-dom'
import { BriefForm } from '../components/BriefForm'
import { useToast } from '../components/Toasts'
import { PageHeader, Panel } from '../components/ui'
import { api } from '../lib/api'
import { EMPTY_BRIEF } from '../lib/brief'
import { eventDate, money, plural } from '../lib/format'
import { useResource } from '../lib/useResource'

export default function PlannerPage() {
  const navigate = useNavigate()
  const toast = useToast()
  const { data } = useResource(api.campaigns)
  const open = data?.filter((campaign) => campaign.status === 'PLANNING') ?? []

  return (
    <>
      <PageHeader title="Campaign planner">Describe the event. You get 4 to 6 recommended channels with a budget, an estimate and a reason for each.</PageHeader>
      <div className="grid items-start gap-5 xl:grid-cols-[minmax(0,1fr)_320px]">
        <Panel className="sm:p-7">
          <BriefForm initial={EMPTY_BRIEF} allowExample submitLabel="Generate recommendations" onSubmit={async (brief) => {
            const campaign = await api.createCampaign(brief)
            toast.success('Campaign created')
            navigate(`/campaigns/${campaign.id}/plan`)
          }} />
        </Panel>
        <Panel title="Continue planning" note="Plans that are not approved yet">
          {open.length === 0 ? <p className="text-sm text-ink-2">No open plans.</p> : (
            <ul className="divide-y divide-line">
              {open.map((campaign) => (
                <li key={campaign.id} className="py-3 first:pt-0 last:pb-0">
                  <Link to={`/campaigns/${campaign.id}/plan`} className="text-sm font-medium hover:text-accent-deep">{campaign.title}</Link>
                  <p className="mt-0.5 text-[13px] text-ink-3">
                    {eventDate(campaign.eventDate)}, {money(campaign.availableBudget)} for {plural(campaign.registrationGoal, 'registration')}
                  </p>
                </li>
              ))}
            </ul>
          )}
        </Panel>
      </div>
    </>
  )
}
