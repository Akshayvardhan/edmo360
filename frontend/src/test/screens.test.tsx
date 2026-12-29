import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Outlet, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { App } from '../App'
import { ToastProvider } from '../components/Toasts'
import { api, ApiError, session } from '../lib/api'
import { AuthProvider } from '../lib/auth'
import type { Campaign, User } from '../lib/types'
import { AssetEditor } from '../pages/campaign/AssetEditor'
import LaunchTab from '../pages/campaign/LaunchTab'
import PlanTab from '../pages/campaign/PlanTab'
import { campaign, googleAd, RULES } from './fixtures'

const advisor: User = { id: 'u2', name: 'Daniel Ortiz', email: 'daniel.ortiz@example.edu', role: 'ADMISSIONS_ADVISOR' }

const renderApp = (path: string) => render(
  <MemoryRouter initialEntries={[path]}><AuthProvider><ToastProvider><App /></ToastProvider></AuthProvider></MemoryRouter>)

/** Renders one campaign screen with a real context but no server. */
function renderInCampaign(ui: React.ReactNode, value: Campaign) {
  const context = { campaign: value, setCampaign: vi.fn(), run: async (action: () => Promise<Campaign>) => { await action(); return true } }
  return render(
    <MemoryRouter>
      <ToastProvider><Routes><Route element={<Outlet context={context} />}><Route path="*" element={ui} /></Route></Routes></ToastProvider>
    </MemoryRouter>)
}

describe('access', () => {
  it('sends visitors to the sign-in page', async () => {
    renderApp('/campaigns')
    expect(await screen.findByRole('button', { name: 'Sign in' })).toBeInTheDocument()
  })

  it('explains a wrong password', async () => {
    vi.spyOn(api, 'login').mockRejectedValue(new ApiError(401, 'BAD_CREDENTIALS', 'The email or password is incorrect.'))
    renderApp('/login')
    await userEvent.type(screen.getByLabelText('Email'), 'priya.nair@example.edu')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('The email or password is incorrect.')
  })

  it.each(['/planner', '/campaigns', '/campaigns/c1/plan', '/approvals', '/activity'])('keeps an Admissions Advisor out of %s', async (path) => {
    session.save('token')
    vi.spyOn(api, 'me').mockResolvedValue(advisor)
    const campaigns = vi.spyOn(api, 'campaigns')
    renderApp(path)
    expect(await screen.findByText('The campaign planner is for Marketing Managers')).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Campaign Planner' })).not.toBeInTheDocument()
    expect(campaigns).not.toHaveBeenCalled()
  })
})

describe('plan editing', () => {
  it('updates estimates while typing, then saves', async () => {
    const save = vi.spyOn(api, 'updatePlan').mockResolvedValue(campaign())
    renderInCampaign(<PlanTab />, campaign())
    const meta = screen.getByText('Why META_ADS').closest('li')!
    const input = within(meta).getByLabelText('Meta Ads budget in dollars')

    await userEvent.clear(input)
    await userEvent.type(input, '1500')

    expect(within(meta).getByText('150 registrations')).toBeInTheDocument()
    await waitFor(() => expect(save).toHaveBeenLastCalledWith('c1', [{ channel: 'META_ADS', budget: 1500, selected: true }]), { timeout: 2000 })
  })

  it('does not save an invalid budget', async () => {
    const save = vi.spyOn(api, 'updatePlan')
    renderInCampaign(<PlanTab />, campaign())
    const input = screen.getByLabelText('Meta Ads budget in dollars')
    await userEvent.type(input, 'x')
    expect(input).toBeInvalid()
    await new Promise((resolve) => setTimeout(resolve, 800))
    expect(save).not.toHaveBeenCalled()
  })
})

describe('asset editor', () => {
  let unsaved: ReturnType<typeof vi.fn<(value: boolean) => void>>
  beforeEach(() => { unsaved = vi.fn() })
  const editor = (asset = googleAd) => renderInCampaign(
    <AssetEditor asset={asset} rules={RULES} onUnsavedChange={unsaved} onApproved={() => {}} onKeepOpen={() => {}} />,
    campaign({ status: 'IN_REVIEW', assets: [asset] }))

  it('shows a failed check while the headline is too long', async () => {
    editor()
    await userEvent.type(screen.getByLabelText('Headline'), ' and everything else')
    expect(screen.getByLabelText('Headline')).toBeInvalid()
    expect(screen.getByText('1 check failed')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Approve' })).not.toBeInTheDocument()
    expect(unsaved).toHaveBeenLastCalledWith(true)
  })

  it('disables approval when the server reports a failed check', () => {
    editor({ ...googleAd, state: 'BLOCKED', checks: [{ code: 'HEADLINE', label: 'Headline', status: 'FAILED', message: '34/30 characters.', recommendation: 'Remove 4.' }] })
    expect(screen.getByRole('button', { name: 'Approve' })).toBeDisabled()
  })
})

describe('launch', () => {
  it('stays disabled until every condition is met', () => {
    renderInCampaign(<LaunchTab />, campaign())
    expect(screen.getByRole('button', { name: 'Launch campaign' })).toBeDisabled()
  })

  it('asks for confirmation before launching', async () => {
    const launch = vi.spyOn(api, 'launch').mockResolvedValue(campaign())
    renderInCampaign(<LaunchTab />, campaign({ status: 'IN_REVIEW', readiness: { ready: true, requirements: [] } }))
    await userEvent.click(screen.getByRole('button', { name: 'Launch campaign' }))
    expect(launch).not.toHaveBeenCalled()
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Launch campaign' }))
    expect(launch).toHaveBeenCalledWith('c1')
  })
})
