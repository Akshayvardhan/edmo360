import { type FormEvent, useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Logo } from '../components/Shell'
import { Button, Field, Notice } from '../components/ui'
import { messageOf } from '../lib/api'
import { useAuth } from '../lib/auth'

/** Published on purpose: these open a sandbox with fictional data. Set VITE_SHOW_DEMO_LOGIN=false to hide them. */
const SHOW_DEMO = import.meta.env.VITE_SHOW_DEMO_LOGIN !== 'false'
const DEMO_PASSWORD = 'Campaign#360'
const DEMO_USERS = [
  { role: 'Marketing Manager', email: 'priya.nair@example.edu', access: 'Plans, approves and launches campaigns' },
  { role: 'Admissions Advisor', email: 'daniel.ortiz@example.edu', access: 'Sees events, blocked from the planner' },
]

export function LoginPage() {
  const { signIn, expired } = useAuth()
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/'
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    document.title = 'Sign in | EDMO 360'
  }, [])

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!email.trim() || !password) {
      setError('Enter your email and password.')
      return
    }
    setBusy(true)
    setError('')
    try {
      const user = await signIn(email.trim(), password)
      navigate(user.role === 'MARKETING_MANAGER' ? from : '/', { replace: true })
    } catch (reason) {
      setError(messageOf(reason))
      setBusy(false)
    }
  }

  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      <main className="flex flex-col px-6 py-8 sm:px-12">
        <Logo />
        <div className="mx-auto my-auto w-full max-w-sm py-10">
          <h1 className="text-2xl">Sign in to Campaign Studio</h1>
          <p className="mt-1.5 text-sm text-ink-2">Connected University marketing and admissions</p>
          <form onSubmit={submit} noValidate className="mt-7 space-y-4">
            {expired && !error && <Notice tone="warn">Your session ended. Sign in to continue.</Notice>}
            {error && <div role="alert"><Notice tone="bad">{error}</Notice></div>}
            <Field label="Email">
              {(control) => <input {...control} type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} />}
            </Field>
            <Field label="Password">
              {(control) => <input {...control} type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />}
            </Field>
            <Button type="submit" variant="primary" busy={busy} className="w-full">Sign in</Button>
          </form>
          {SHOW_DEMO && (
            <section className="mt-9 border-t border-line pt-6">
              <h2 className="text-sm">Demo accounts</h2>
              <p className="mt-1 text-[13px] text-ink-3">Choose one to fill in the form. All data is fictional.</p>
              <div className="mt-3 divide-y divide-line rounded-md border border-line">
                {DEMO_USERS.map((user) => (
                  <button key={user.email} type="button" className="block w-full px-3.5 py-3 text-left hover:bg-wash"
                    onClick={() => { setEmail(user.email); setPassword(DEMO_PASSWORD); setError('') }}>
                    <span className="block text-sm font-medium">{user.role}</span>
                    <span className="block text-[13px] text-ink-3">{user.access}</span>
                  </button>
                ))}
              </div>
            </section>
          )}
        </div>
      </main>
      <aside className="hidden flex-col justify-center bg-ink px-14 text-white lg:flex">
        <p className="max-w-[22ch] text-3xl leading-snug font-semibold tracking-tight">From event brief to approved campaign, with every decision on record.</p>
        <ol className="mt-10 max-w-md">
          {[
            ['Brief', 'Event, audience, goal and budget'],
            ['Plan', 'Channels with reasons and estimates'],
            ['Review', 'Copy checked against ad limits and claims rules'],
            ['Launch', 'Opens only when every asset is approved'],
          ].map(([step, detail]) => (
            <li key={step} className="grid grid-cols-[84px_1fr] border-t border-white/15 py-3.5 text-sm">
              <span className="font-medium">{step}</span>
              <span className="text-white/70">{detail}</span>
            </li>
          ))}
        </ol>
      </aside>
    </div>
  )
}
