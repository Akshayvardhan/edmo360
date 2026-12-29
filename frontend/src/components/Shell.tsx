import {
  Activity, BarChart3, CalendarDays, CheckSquare, LayoutDashboard, LogOut, type LucideIcon, Megaphone, Menu, PenLine,
  Route, Settings, X,
} from 'lucide-react'
import { Suspense, useEffect, useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../lib/auth'
import type { Role } from '../lib/types'
import { cx, Loading } from './ui'

const MANAGER_NAV: { to: string; label: string; icon: LucideIcon }[] = [
  { to: '/', label: 'Overview', icon: LayoutDashboard },
  { to: '/planner', label: 'Campaign Planner', icon: Route },
  { to: '/campaigns', label: 'Campaigns', icon: Megaphone },
  { to: '/studio', label: 'Creative Studio', icon: PenLine },
  { to: '/approvals', label: 'Approvals', icon: CheckSquare },
  { to: '/analytics', label: 'Analytics', icon: BarChart3 },
  { to: '/activity', label: 'Activity Log', icon: Activity },
  { to: '/settings', label: 'Settings', icon: Settings },
]
const NAV: Record<Role, typeof MANAGER_NAV> = {
  MARKETING_MANAGER: MANAGER_NAV,
  ADMISSIONS_ADVISOR: [{ to: '/', label: 'Upcoming events', icon: CalendarDays }],
}
export const ROLE_NAMES: Record<Role, string> = {
  MARKETING_MANAGER: 'Marketing Manager',
  ADMISSIONS_ADVISOR: 'Admissions Advisor',
}

export function Logo({ light }: { light?: boolean }) {
  return (
    <span className={cx('inline-flex items-center gap-2.5 font-semibold tracking-tight', light && 'text-white')}>
      <img src="/favicon.svg" alt="" className="size-7" />
      EDMO 360
    </span>
  )
}

export function Shell() {
  const { user, signOut } = useAuth()
  const { pathname } = useLocation()
  const [menuOpen, setMenuOpen] = useState(false)
  useEffect(() => {
    setMenuOpen(false)
    window.scrollTo(0, 0)
  }, [pathname])
  if (!user) return null

  return (
    <div className="min-h-screen lg:grid lg:grid-cols-[232px_minmax(0,1fr)]">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:z-50 focus:m-2 focus:rounded focus:bg-white focus:p-2">
        Skip to content
      </a>
      <div className="flex items-center justify-between border-b border-line px-4 py-3 lg:hidden">
        <Logo />
        <button type="button" onClick={() => setMenuOpen((open) => !open)} aria-expanded={menuOpen} aria-controls="navigation"
          aria-label={menuOpen ? 'Close menu' : 'Open menu'} className="rounded-md p-2 hover:bg-wash">
          {menuOpen ? <X size={20} aria-hidden /> : <Menu size={20} aria-hidden />}
        </button>
      </div>
      <div id="navigation" className={cx('border-line bg-wash lg:sticky lg:top-0 lg:flex lg:h-screen lg:flex-col lg:border-r',
        menuOpen ? 'border-b' : 'hidden')}>
        <div className="hidden px-5 pt-5 pb-6 lg:block">
          <Logo />
          <p className="mt-2 text-[13px] text-ink-3">Connected University</p>
        </div>
        <nav aria-label="Main" className="flex-1 space-y-0.5 p-3 lg:py-0">
          {NAV[user.role].map(({ to, label, icon: Icon }) => (
            <NavLink key={to} to={to} end={to === '/'}
              className={({ isActive }) => cx('flex items-center gap-2.5 rounded-md px-2.5 py-2 text-sm font-medium transition-colors',
                isActive ? 'bg-white text-ink shadow-[0_0_0_1px_var(--color-line)]' : 'text-ink-2 hover:text-ink')}>
              {({ isActive }) => (
                <>
                  <Icon size={17} className={isActive ? 'text-accent' : 'text-ink-3'} aria-hidden />
                  {label}
                </>
              )}
            </NavLink>
          ))}
        </nav>
        <div className="flex items-center justify-between gap-2 border-t border-line p-4">
          <div className="min-w-0">
            <p className="truncate text-sm font-medium">{user.name}</p>
            <p className="truncate text-[13px] text-ink-3">{ROLE_NAMES[user.role]}</p>
          </div>
          <button type="button" onClick={signOut} aria-label="Sign out" title="Sign out" className="rounded-md p-2 text-ink-3 hover:bg-white hover:text-ink">
            <LogOut size={17} aria-hidden />
          </button>
        </div>
      </div>
      <main id="main" className="min-w-0 px-4 py-6 sm:px-8 lg:py-8">
        <div className="mx-auto max-w-[1240px]">
          <Suspense fallback={<Loading />}>
            <Outlet />
          </Suspense>
        </div>
      </main>
    </div>
  )
}
