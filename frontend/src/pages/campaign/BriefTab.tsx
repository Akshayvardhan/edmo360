import { useNavigate } from 'react-router-dom'
import { BriefForm } from '../../components/BriefForm'
import { ButtonLink, EmptyState, Notice, Panel } from '../../components/ui'
import { api } from '../../lib/api'
import { useCampaign } from './CampaignLayout'

export default function BriefTab() {
  const { campaign, setCampaign } = useCampaign()
  const navigate = useNavigate()
  if (campaign.status !== 'PLANNING') {
    return <EmptyState title="The brief is locked" action={<ButtonLink to="../approval">Go to plan approval</ButtonLink>}>Reopen the plan before changing the brief.</EmptyState>
  }
  const { brief } = campaign
  return (
    <Panel title="Edit brief" className="max-w-3xl sm:p-7">
      <BriefForm submitLabel="Save and generate recommendations"
        initial={{ ...brief, title: campaign.title, eventTime: brief.eventTime.slice(0, 5), registrationGoal: String(brief.registrationGoal), paidBudget: String(brief.paidBudget) }}
        footer={<div className="mt-6"><Notice tone="warn">Saving replaces the current budgets{campaign.assets.length > 0 && ' and removes the drafted assets'}, because they were based on the old brief.</Notice></div>}
        onSubmit={async (input) => {
          setCampaign(await api.updateBrief(campaign.id, input))
          navigate('../plan')
        }} />
    </Panel>
  )
}
