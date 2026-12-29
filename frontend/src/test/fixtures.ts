import { readFileSync } from 'node:fs'
import type { Asset, Campaign, ComplianceRules, Recommendation } from '../lib/types'

const readJson = (path: string) => JSON.parse(readFileSync(path, 'utf8'))

/** The backend's own files, so both checkers are tested against the same rules and the same examples. */
export const RULES: ComplianceRules = readJson('../backend/src/main/resources/compliance-rules.json')
export const CLAIM_CASES: { text: string; rule: string | null }[] = readJson('../backend/src/test/resources/compliance-cases.json')

const recommendation = (channel: Recommendation['channel'], costPerRegistration: number, budget: number): Recommendation => ({
  channel, costPerRegistration, budget, recommendedBudget: budget, selected: true, audience: 'Audience', objective: 'Objective',
  rationale: `Why ${channel}`, basis: 'Basis', estimatedRegistrations: Math.floor(budget / costPerRegistration), goalContribution: 0,
})

export const googleAd: Asset = {
  id: 'asset-1', type: 'AD', channel: 'GOOGLE_SEARCH', name: 'Google Search ad', headline: 'Online MBA Webinar',
  primaryText: 'Curriculum and costs explained.', description: 'Free webinar on Jan 14.', callToAction: 'Register', benefits: [],
  formFields: null, audience: 'Audience', objective: 'Objective', state: 'PENDING', generator: 'TEMPLATE', revision: 1,
  approvedBy: null, approvedAt: null, updatedAt: '2026-12-01T10:00:00Z',
  checks: [{ code: 'HEADLINE', label: 'Headline', status: 'PASSED', message: '18/30 characters', recommendation: null }],
}

export function campaign(overrides: Partial<Campaign> = {}): Campaign {
  return {
    id: 'c1', title: 'Online MBA Admissions Webinar', status: 'PLANNING', createdBy: 'Priya Nair',
    createdAt: '2026-12-01T10:00:00Z', updatedAt: '2026-12-01T10:00:00Z', daysToEvent: 60,
    brief: { eventType: 'WEBINAR', program: 'Online MBA', eventDate: '2027-01-14', eventTime: '18:00:00', audience: 'Working professionals', registrationGoal: 500, paidBudget: 4000 },
    plan: {
      channels: [recommendation('META_ADS', 10, 1000), recommendation('EMAIL', 4, 600)], approvedBy: null, approvedAt: null,
      summary: { availableBudget: 4000, selectedBudget: 1600, remainingBudget: 2400, budgetUtilization: 40, estimatedRegistrations: 250, registrationGoal: 500, goalAchievement: 50, topChannel: 'EMAIL', warnings: [] },
    },
    assets: [], approvals: { approved: 0, pending: 0, blocked: 0, total: 0 },
    readiness: { ready: false, requirements: [{ code: 'PLAN_APPROVED', label: 'Campaign plan is approved', met: false, detail: 'Review the plan' }] },
    health: { status: 'HEALTHY', reasons: [] }, launch: null, ...overrides,
  }
}
