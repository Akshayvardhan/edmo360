import { describe, expect, it } from 'vitest'
import { EMPTY_BRIEF, exampleBrief, validateBrief } from '../lib/brief'
import { estimateRegistrations, parseBudget, planTotals } from '../lib/plan'

describe('plan calculations', () => {
  it('divides budget by cost per registration and rounds down', () => {
    expect(estimateRegistrations(1000, 22)).toBe(45)
    expect(estimateRegistrations(0.3, 0.1)).toBe(3)
  })

  it('totals only the selected channels', () => {
    const totals = planTotals([
      { budget: 1500, costPerRegistration: 10, selected: true },
      { budget: 600, costPerRegistration: 4, selected: true },
      { budget: 9000, costPerRegistration: 38, selected: false },
    ], 4000, 500)
    expect(totals).toEqual({ spend: 2100, remaining: 1900, registrations: 300, goalAchievement: 60, utilization: 52.5 })
  })

  it('reads typed budgets and rejects anything that is not an amount', () => {
    expect(parseBudget('$1,250.50')).toBe(1250.5)
    expect(parseBudget('')).toBe(0)
    for (const text of ['-5', 'abc', '1e5', '1.234', '1000001']) expect(parseBudget(text)).toBeNull()
  })
})

describe('brief validation', () => {
  it('asks for every field when the form is empty', () => {
    expect(Object.keys(validateBrief(EMPTY_BRIEF))).toHaveLength(8)
  })

  it('accepts the example, before and after its original date', () => {
    for (const now of [new Date(2026, 11, 30), new Date(2027, 5, 1)]) {
      const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
      expect(validateBrief(exampleBrief(now), today)).toEqual({})
    }
    expect(exampleBrief(new Date(2026, 11, 30)).eventDate).toBe('2027-01-14')
  })

  it('rejects past dates and impossible numbers', () => {
    const errors = validateBrief({ ...exampleBrief(), eventDate: '2020-01-01', registrationGoal: '1.5', paidBudget: '-5' })
    expect(Object.keys(errors)).toEqual(['eventDate', 'registrationGoal', 'paidBudget'])
  })
})
