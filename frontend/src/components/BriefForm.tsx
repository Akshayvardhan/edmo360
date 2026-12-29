import { type FormEvent, type ReactNode, useState } from 'react'
import { ApiError } from '../lib/api'
import { type BriefDraft, type BriefErrors, exampleBrief, toBriefInput, todayIso, validateBrief } from '../lib/brief'
import { count, EVENT_TYPES, eventDateLong, eventTime, money } from '../lib/format'
import type { BriefInput } from '../lib/types'
import { useToast } from './Toasts'
import { Button, cx, Field } from './ui'

const STEPS: { title: string; intro: string; fields: (keyof BriefDraft)[] }[] = [
  { title: 'Event', intro: 'What are you promoting, and when does it happen?', fields: ['eventType', 'program', 'title', 'eventDate', 'eventTime'] },
  { title: 'Audience and goal', intro: 'These decide which channels are recommended and how the budget is split.', fields: ['audience', 'registrationGoal', 'paidBudget'] },
  { title: 'Review', intro: 'Check the details, then generate channel recommendations.', fields: [] },
]

export function BriefForm({ initial, submitLabel, onSubmit, allowExample, footer }: {
  initial: BriefDraft
  submitLabel: string
  onSubmit: (brief: BriefInput) => Promise<void>
  allowExample?: boolean
  footer?: ReactNode
}) {
  const [draft, setDraft] = useState(initial)
  const [errors, setErrors] = useState<BriefErrors>({})
  const [step, setStep] = useState(0)
  const [busy, setBusy] = useState(false)
  const toast = useToast()
  const current = STEPS[step]!

  const set = (field: keyof BriefDraft) => (event: { target: { value: string } }) => {
    setDraft((previous) => ({ ...previous, [field]: event.target.value }))
    setErrors((previous) => ({ ...previous, [field]: undefined }))
  }

  async function next(event: FormEvent) {
    event.preventDefault()
    const found = validateBrief(draft)
    const inStep = Object.fromEntries(Object.entries(found).filter(([field]) =>
      step === 2 || current.fields.includes(field as keyof BriefDraft)))
    setErrors(inStep)
    if (Object.keys(inStep).length > 0) return
    if (step < 2) {
      setStep(step + 1)
      return
    }
    setBusy(true)
    try {
      await onSubmit(toBriefInput(draft))
    } catch (error) {
      if (error instanceof ApiError && Object.keys(error.fields).length > 0) {
        const fields = error.fields as BriefErrors
        setErrors(fields)
        setStep(STEPS[0]!.fields.some((field) => fields[field]) ? 0 : 1)
      }
      toast.error(error)
      setBusy(false)
    }
  }

  const rows: [string, string, number][] = step < 2 ? [] : [
    ['Event type', draft.eventType && EVENT_TYPES[draft.eventType], 0],
    ['Program', draft.program, 0],
    ['Title', draft.title, 0],
    ['Date and time', `${eventDateLong(draft.eventDate)}, ${eventTime(draft.eventTime)}`, 0],
    ['Audience', draft.audience, 1],
    ['Registration goal', count(Number(draft.registrationGoal)), 1],
    ['Paid budget', money(Number(draft.paidBudget)), 1],
  ]

  return (
    <form onSubmit={next} noValidate>
      <ol className="mb-8 grid grid-cols-3 gap-2" aria-label="Progress">
        {STEPS.map((item, index) => (
          <li key={item.title} aria-current={index === step ? 'step' : undefined}>
            <button type="button" disabled={index >= step} onClick={() => setStep(index)}
              className={cx('w-full border-t-[3px] pt-2.5 text-left text-sm font-medium', index <= step ? 'border-accent' : 'border-line',
                index === step ? 'text-ink' : 'text-ink-3')}>
              {index + 1}. {item.title}
            </button>
          </li>
        ))}
      </ol>

      <div className="mb-5 flex flex-wrap items-start justify-between gap-3">
        <p className="text-sm text-ink-2">{current.intro}</p>
        {allowExample && step === 0 && (
          <Button small onClick={() => { setDraft(exampleBrief()); setErrors({}) }}>Fill in an example</Button>
        )}
      </div>

      {step === 0 && (
        <div className="grid gap-5 sm:grid-cols-2">
          <Field label="Event type" error={errors.eventType} hint="On-campus events cost more per registration.">
            {(control) => (
              <select {...control} value={draft.eventType} onChange={set('eventType')}>
                <option value="" disabled>Choose a type</option>
                {Object.entries(EVENT_TYPES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select>
            )}
          </Field>
          <Field label="Academic program" error={errors.program} hint="Appears in ads and on the landing page.">
            {(control) => <input {...control} value={draft.program} onChange={set('program')} placeholder="Online MBA" />}
          </Field>
          <div className="sm:col-span-2">
            <Field label="Campaign title" error={errors.title} hint="Also used as the event name that prospects see.">
              {(control) => <input {...control} value={draft.title} onChange={set('title')} placeholder="Online MBA Admissions Webinar" />}
            </Field>
          </div>
          <Field label="Event date" error={errors.eventDate}>
            {(control) => <input {...control} type="date" min={todayIso()} value={draft.eventDate} onChange={set('eventDate')} />}
          </Field>
          <Field label="Event time" error={errors.eventTime} hint="Eastern Time">
            {(control) => <input {...control} type="time" value={draft.eventTime} onChange={set('eventTime')} />}
          </Field>
        </div>
      )}

      {step === 1 && (
        <div className="grid gap-5 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <Field label="Target audience" error={errors.audience} hint="Describe who should register, for example their age, job or stage of study.">
              {(control) => <input {...control} value={draft.audience} onChange={set('audience')} placeholder="Working professionals aged 22–35" />}
            </Field>
          </div>
          <Field label="Registration goal" error={errors.registrationGoal} hint="How many people should sign up.">
            {(control) => <input {...control} inputMode="numeric" value={draft.registrationGoal} onChange={set('registrationGoal')} placeholder="500" />}
          </Field>
          <Field label="Paid marketing budget (USD)" error={errors.paidBudget} hint="The most you can spend across all channels.">
            {(control) => <input {...control} inputMode="decimal" value={draft.paidBudget} onChange={set('paidBudget')} placeholder="4000" />}
          </Field>
        </div>
      )}

      {step === 2 && (
        <dl className="divide-y divide-line border-y border-line">
          {rows.map(([label, value, target]) => (
            <div key={label} className="grid grid-cols-[1fr_auto] gap-x-4 py-3 text-sm sm:grid-cols-[180px_1fr_auto]">
              <dt className="text-ink-3">{label}</dt>
              <dd className="order-3 col-span-2 font-medium sm:order-none sm:col-span-1">{value}</dd>
              <button type="button" onClick={() => setStep(target)} aria-label={`Change ${label.toLowerCase()}`} className="text-accent-deep hover:underline">Change</button>
            </div>
          ))}
        </dl>
      )}

      {footer}
      <div className="mt-8 flex justify-between gap-2">
        {step > 0 ? <Button onClick={() => setStep(step - 1)}>Back</Button> : <span />}
        <Button type="submit" variant="primary" busy={busy}>{step < 2 ? 'Continue' : submitLabel}</Button>
      </div>
    </form>
  )
}
