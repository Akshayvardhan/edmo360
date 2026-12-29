import { lazy, type ReactNode } from 'react'
import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { Logo, Shell } from './components/Shell'
import { ButtonLink, EmptyState, PageHeader } from './components/ui'
import { useAuth } from './lib/auth'
import type { Role } from './lib/types'
import { LoginPage } from './pages/LoginPage'

const OverviewPage = lazy(() => import('./pages/OverviewPage'))
const EventsPage = lazy(() => import('./pages/EventsPage'))
const PlannerPage = lazy(() => import('./pages/PlannerPage'))
const CampaignsPage = lazy(() => import('./pages/CampaignsPage'))
const StudioPage = lazy(() => import('./pages/StudioPage'))
const ApprovalsPage = lazy(() => import('./pages/ApprovalsPage'))
const AnalyticsPage = lazy(() => import('./pages/AnalyticsPage'))
const ActivityPage = lazy(() => import('./pages/ActivityPage'))
const SettingsPage = lazy(() => import('./pages/SettingsPage'))
const CampaignLayout = lazy(() => import('./pages/campaign/CampaignLayout'))
const PlanTab = lazy(() => import('./pages/campaign/PlanTab'))
const BriefTab = lazy(() => import('./pages/campaign/BriefTab'))
const ApprovalTab = lazy(() => import('./pages/campaign/ApprovalTab'))
const CreativeTab = lazy(() => import('./pages/campaign/CreativeTab'))
const LaunchTab = lazy(() => import('./pages/campaign/LaunchTab'))
const HistoryTab = lazy(() => import('./pages/campaign/HistoryTab'))

export function App() {
  const { user, checking } = useAuth()
  if (checking) {
    return (
      <div role="status" className="grid min-h-screen place-content-center justify-items-center gap-3 text-sm text-ink-2">
        <Logo />
        Connecting to the server
      </div>
    )
  }
  return (
    <Routes>
      <Route path="/login" element={user ? <Navigate to="/" replace /> : <LoginPage />} />
      <Route element={<RequireSignIn><Shell /></RequireSignIn>}>
        <Route index element={user?.role === 'MARKETING_MANAGER' ? <OverviewPage /> : <EventsPage />} />
        <Route path="planner" element={<ManagerOnly><PlannerPage /></ManagerOnly>} />
        <Route path="campaigns" element={<ManagerOnly><CampaignsPage /></ManagerOnly>} />
        <Route path="campaigns/:id" element={<ManagerOnly><CampaignLayout /></ManagerOnly>}>
          <Route index element={null} />
          <Route path="plan" element={<PlanTab />} />
          <Route path="brief" element={<BriefTab />} />
          <Route path="approval" element={<ApprovalTab />} />
          <Route path="creative" element={<CreativeTab />} />
          <Route path="launch" element={<LaunchTab />} />
          <Route path="history" element={<HistoryTab />} />
        </Route>
        <Route path="studio" element={<ManagerOnly><StudioPage /></ManagerOnly>} />
        <Route path="approvals" element={<ManagerOnly><ApprovalsPage /></ManagerOnly>} />
        <Route path="analytics" element={<ManagerOnly><AnalyticsPage /></ManagerOnly>} />
        <Route path="activity" element={<ManagerOnly><ActivityPage /></ManagerOnly>} />
        <Route path="settings" element={<ManagerOnly><SettingsPage /></ManagerOnly>} />
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  )
}

function RequireSignIn({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  const location = useLocation()
  return user ? children : <Navigate to="/login" replace state={{ from: location.pathname }} />
}

/** Hides pages the role cannot use. The API refuses the requests as well, so this is only for clarity. */
export function ManagerOnly({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  const allowed: Role = 'MARKETING_MANAGER'
  if (user?.role === allowed) return children
  return (
    <>
      <PageHeader title="No access" />
      <EmptyState title="The campaign planner is for Marketing Managers" action={<ButtonLink to="/">See upcoming events</ButtonLink>}>
        Admissions Advisors can follow the event calendar. Ask your marketing team if you need campaign details.
      </EmptyState>
    </>
  )
}

function NotFound() {
  return (
    <>
      <PageHeader title="Page not found" />
      <EmptyState title="There is nothing at this address" action={<ButtonLink to="/">Go to the overview</ButtonLink>}>
        The link may be old or mistyped.
      </EmptyState>
    </>
  )
}
