/** Mirrors the DTOs of the Spring Boot API. */

export type Role = 'MARKETING_MANAGER' | 'ADMISSIONS_ADVISOR'
export type Channel = 'GOOGLE_SEARCH' | 'META_ADS' | 'LINKEDIN_ADS' | 'RETARGETING' | 'EMAIL' | 'ORGANIC_SOCIAL'
export type EventType = 'WEBINAR' | 'INFO_SESSION' | 'WORKSHOP' | 'OPEN_HOUSE' | 'CAMPUS_TOUR'
export type CampaignStatus = 'PLANNING' | 'IN_REVIEW' | 'LAUNCHED'
export type HealthStatus = 'HEALTHY' | 'NEEDS_ATTENTION' | 'BLOCKED'
export type AssetType = 'AD' | 'LANDING_PAGE' | 'REGISTRATION_FORM'
export type ReviewState = 'APPROVED' | 'PENDING' | 'BLOCKED'
export type FieldType = 'TEXT' | 'EMAIL' | 'PHONE' | 'CHECKBOX'
export type CheckStatus = 'PASSED' | 'WARNING' | 'FAILED'

export interface User {
  id: string
  name: string
  email: string
  role: Role
}

export interface Brief {
  eventType: EventType
  program: string
  eventDate: string
  eventTime: string
  audience: string
  registrationGoal: number
  paidBudget: number
}

export interface BriefInput extends Brief {
  title: string
}

export interface PlanWarning {
  code: 'NO_CHANNELS' | 'EMPTY_BUDGET' | 'OVER_BUDGET' | 'BELOW_GOAL' | 'CONCENTRATED' | 'SHORT_LEAD_TIME'
  blocking: boolean
  message: string
  suggestion: string
}

export interface PlanSummary {
  availableBudget: number
  selectedBudget: number
  remainingBudget: number
  budgetUtilization: number
  estimatedRegistrations: number
  registrationGoal: number
  goalAchievement: number
  topChannel: Channel | null
  warnings: PlanWarning[]
}

export interface Recommendation {
  channel: Channel
  audience: string
  objective: string
  rationale: string
  basis: string
  costPerRegistration: number
  recommendedBudget: number
  budget: number
  selected: boolean
  estimatedRegistrations: number
  goalContribution: number
}

export interface FormField {
  key: string
  label: string
  type: FieldType
  required: boolean
}

export interface Check {
  code: string
  label: string
  status: CheckStatus
  message: string
  recommendation: string | null
}

export interface AssetCopy {
  headline: string
  primaryText: string
  description: string
  callToAction: string
  benefits: string[]
  formFields: FormField[] | null
}

export interface Asset extends AssetCopy {
  id: string
  type: AssetType
  channel: Channel | null
  name: string
  audience: string
  objective: string
  state: ReviewState
  generator: 'TEMPLATE' | 'LLM'
  revision: number
  approvedBy: string | null
  approvedAt: string | null
  updatedAt: string
  checks: Check[]
}

export interface ApprovalProgress {
  approved: number
  pending: number
  blocked: number
  total: number
}

export interface Requirement {
  code: string
  label: string
  met: boolean
  detail: string
}

export interface Campaign {
  id: string
  title: string
  status: CampaignStatus
  createdBy: string
  createdAt: string
  updatedAt: string
  brief: Brief
  daysToEvent: number
  plan: { summary: PlanSummary; channels: Recommendation[]; approvedBy: string | null; approvedAt: string | null }
  assets: Asset[]
  approvals: ApprovalProgress
  readiness: { ready: boolean; requirements: Requirement[] }
  health: { status: HealthStatus; reasons: string[] }
  launch: {
    launchedAt: string
    launchedBy: string
    totalBudget: number
    estimatedRegistrations: number
    channels: { channel: Channel; budget: number; estimatedRegistrations: number }[]
  } | null
}

export interface CampaignListItem {
  id: string
  title: string
  eventType: EventType
  program: string
  eventDate: string
  status: CampaignStatus
  health: HealthStatus
  availableBudget: number
  allocatedBudget: number
  estimatedRegistrations: number
  registrationGoal: number
  approvals: ApprovalProgress
  updatedAt: string
}

export interface Optimization {
  changes: {
    channel: Channel
    costPerRegistration: number
    budgetBefore: number
    budgetAfter: number
    registrationsBefore: number
    registrationsAfter: number
    reason: string
  }[]
  registrationsBefore: number
  registrationsAfter: number
  spendBefore: number
  spendAfter: number
  unallocated: number
  explanation: string[]
}

export interface AuditEntry {
  id: number
  userId: string
  userName: string
  action: string
  campaignId: string
  campaignTitle: string
  details: string
  createdAt: string
}

export interface AuditPage {
  entries: AuditEntry[]
  page: number
  totalPages: number
  totalEntries: number
}

export interface UniversityEvent {
  id: string
  title: string
  eventType: EventType
  program: string
  eventDate: string
  eventTime: string
  location: string
}

export interface ChannelTotal {
  channel: Channel
  budget: number
  estimatedRegistrations: number
  campaigns: number
}

export interface Dashboard {
  totalCampaigns: number
  activeCampaigns: number
  pendingApprovals: number
  estimatedRegistrations: number
  allocatedBudget: number
  statusCounts: Record<CampaignStatus, number>
  channels: ChannelTotal[]
  campaigns: CampaignListItem[]
  recentActivity: AuditEntry[]
  upcomingEvents: UniversityEvent[]
}

export interface CopyLimits {
  headline: number
  primaryText: number
  description: number
  callToAction: number
}

export interface ClaimRule {
  code: string
  label: string
  message: string
  recommendation: string
  patterns: string[]
}

export interface ComplianceRules {
  limits: Record<string, CopyLimits>
  negatedClaim: string
  claims: ClaimRule[]
  cautions: ClaimRule[]
  form: { consentKey: string; emailKey: string; supportedTypes: string[] }
}

export interface Reference {
  planning: {
    minimumShare: number
    concentrationThreshold: number
    eventCostMultipliers: Record<EventType, number>
    channels: { channel: Channel; costPerRegistration: number; maximumShare: number; basis: string }[]
  }
  compliance: ComplianceRules
  aiEnabled: boolean
}
