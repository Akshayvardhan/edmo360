import type { BriefInput, EventType } from './types'

/** Form state: numbers stay text until submission, so the inputs behave normally while typing. */
export interface BriefDraft {
  eventType: EventType | ''
  program: string
  title: string
  eventDate: string
  eventTime: string
  audience: string
  registrationGoal: string
  paidBudget: string
}

export type BriefErrors = Partial<Record<keyof BriefDraft, string>>

export const EMPTY_BRIEF: BriefDraft = {
  eventType: '', program: '', title: '', eventDate: '', eventTime: '', audience: '', registrationGoal: '', paidBudget: '',
}

export function todayIso(now = new Date()) {
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

/** The example from the product brief. Once January 14, 2027 has passed it moves three weeks ahead. */
export function exampleBrief(now = new Date()): BriefDraft {
  const planned = '2027-01-14'
  const later = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 21)
  return {
    eventType: 'WEBINAR',
    program: 'Online MBA',
    title: 'Online MBA Admissions Webinar',
    eventDate: todayIso(now) < planned ? planned : todayIso(later),
    eventTime: '18:00',
    audience: 'Working professionals aged 22–35',
    registrationGoal: '500',
    paidBudget: '4000',
  }
}

export function validateBrief(draft: BriefDraft, today = todayIso()): BriefErrors {
  const errors: BriefErrors = {}
  const length = (field: 'program' | 'title' | 'audience', min: number, max: number, empty: string) => {
    const size = draft[field].trim().length
    if (size === 0) errors[field] = empty
    else if (size < min || size > max) errors[field] = `Use ${min} to ${max} characters`
  }
  if (!draft.eventType) errors.eventType = 'Choose an event type'
  length('program', 2, 80, 'Enter a program')
  length('title', 5, 120, 'Enter a campaign title')
  if (!draft.eventDate) errors.eventDate = 'Choose a date'
  else if (draft.eventDate < today) errors.eventDate = 'Choose a date in the future'
  if (!draft.eventTime) errors.eventTime = 'Choose a time'
  length('audience', 5, 160, 'Describe the audience')

  const goal = Number(draft.registrationGoal)
  if (!draft.registrationGoal.trim()) errors.registrationGoal = 'Enter a registration goal'
  else if (!Number.isInteger(goal) || goal < 1 || goal > 100_000) errors.registrationGoal = 'Enter a whole number from 1 to 100,000'

  const budget = Number(draft.paidBudget)
  if (!draft.paidBudget.trim()) errors.paidBudget = 'Enter a budget'
  else if (!/^\d+(\.\d{1,2})?$/.test(draft.paidBudget.trim()) || budget < 100 || budget > 1_000_000) {
    errors.paidBudget = 'Enter an amount from $100 to $1,000,000'
  }
  return errors
}

/** Call only after validateBrief returned no errors. */
export function toBriefInput(draft: BriefDraft): BriefInput {
  return {
    eventType: draft.eventType as EventType,
    program: draft.program.trim(),
    title: draft.title.trim(),
    eventDate: draft.eventDate,
    eventTime: draft.eventTime,
    audience: draft.audience.trim(),
    registrationGoal: Number(draft.registrationGoal),
    paidBudget: Number(draft.paidBudget),
  }
}
