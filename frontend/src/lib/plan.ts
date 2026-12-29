import type { Recommendation } from './types'

/**
 * The estimate formula, repeated here only so numbers move while someone types.
 * The server recalculates everything when the change is saved, and its answer replaces this one.
 */
export function estimateRegistrations(budget: number, costPerRegistration: number) {
  // Whole cents avoid floating-point surprises such as 0.3 / 0.1 = 2.99.
  return Math.floor(Math.round(budget * 100) / Math.round(costPerRegistration * 100))
}

export function planTotals(channels: Pick<Recommendation, 'budget' | 'selected' | 'costPerRegistration'>[],
                           availableBudget: number, goal: number) {
  const selected = channels.filter((channel) => channel.selected)
  const spend = selected.reduce((sum, channel) => sum + Math.round(channel.budget * 100), 0) / 100
  const registrations = selected.reduce(
    (sum, channel) => sum + estimateRegistrations(channel.budget, channel.costPerRegistration), 0)
  return {
    spend,
    remaining: Math.round((availableBudget - spend) * 100) / 100,
    registrations,
    goalAchievement: goal > 0 ? (registrations / goal) * 100 : 0,
    utilization: availableBudget > 0 ? (spend / availableBudget) * 100 : 0,
  }
}

/** Reads a typed amount. Returns null while it is not a valid budget. */
export function parseBudget(text: string): number | null {
  const cleaned = text.replace(/[$,\s]/g, '')
  if (cleaned === '') return 0
  if (!/^\d{1,7}(\.\d{0,2})?$/.test(cleaned)) return null
  const value = Number(cleaned)
  return value <= 1_000_000 ? value : null
}
