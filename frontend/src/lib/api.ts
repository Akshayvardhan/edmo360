import type {
  AssetCopy, AuditPage, BriefInput, Campaign, CampaignListItem, Channel, Dashboard, Optimization, Reference,
  UniversityEvent, User,
} from './types'

const BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '')
const TOKEN_KEY = 'edmo360.token'

/** An error the API explained. `reasons` lists why a gate refused; `fields` holds validation messages. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
    readonly reasons: string[] = [],
    readonly fields: Record<string, string> = {},
  ) {
    super(message)
  }
}

export const session = {
  get token() {
    return localStorage.getItem(TOKEN_KEY)
  },
  save(token: string) {
    localStorage.setItem(TOKEN_KEY, token)
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY)
  },
  /** Set by the auth provider, so an expired token leads back to the sign-in page. */
  onExpired: () => {},
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const token = session.token
  let response: Response
  try {
    response = await fetch(`${BASE_URL}/api${path}`, {
      method,
      headers: {
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'OFFLINE', 'The server cannot be reached. Check your connection and try again.')
  }
  if (response.ok) return (await response.json()) as T

  const error = await response.json().catch(() => ({}))
  if (response.status === 401 && token) session.onExpired()
  throw new ApiError(response.status, error.code ?? 'UNKNOWN', error.message ?? 'The request could not be completed.',
    error.reasons, error.fields)
}

const campaign = (id: string) => `/campaigns/${encodeURIComponent(id)}`
const asset = (id: string, assetId: string) => `${campaign(id)}/assets/${encodeURIComponent(assetId)}`

export interface AuditQuery {
  campaignId?: string
  userId?: string
  action?: string
  from?: string
  to?: string
  page?: number
}

export const api = {
  login: (email: string, password: string) =>
    request<{ token: string; user: User }>('POST', '/auth/login', { email, password }),
  me: () => request<User>('GET', '/auth/me'),
  events: () => request<UniversityEvent[]>('GET', '/events'),
  dashboard: () => request<Dashboard>('GET', '/dashboard'),
  reference: () => request<Reference>('GET', '/reference'),

  campaigns: () => request<CampaignListItem[]>('GET', '/campaigns'),
  campaign: (id: string) => request<Campaign>('GET', campaign(id)),
  createCampaign: (brief: BriefInput) => request<Campaign>('POST', '/campaigns', brief),
  updateBrief: (id: string, brief: BriefInput) => request<Campaign>('PUT', `${campaign(id)}/brief`, brief),
  regenerateRecommendations: (id: string) => request<Campaign>('POST', `${campaign(id)}/recommendations`),
  updatePlan: (id: string, channels: { channel: Channel; budget: number; selected: boolean }[]) =>
    request<Campaign>('PUT', `${campaign(id)}/plan`, { channels }),
  previewOptimization: (id: string) => request<Optimization>('GET', `${campaign(id)}/plan/optimization`),
  applyOptimization: (id: string) => request<Campaign>('POST', `${campaign(id)}/plan/optimization`),
  approvePlan: (id: string) => request<Campaign>('POST', `${campaign(id)}/plan/approval`),
  reopenPlan: (id: string) => request<Campaign>('POST', `${campaign(id)}/plan/reopening`),

  editAsset: (id: string, assetId: string, revision: number, copy: AssetCopy) =>
    request<Campaign>('PUT', asset(id, assetId), { revision, ...copy }),
  regenerateAsset: (id: string, assetId: string) => request<Campaign>('POST', `${asset(id, assetId)}/regeneration`),
  approveAsset: (id: string, assetId: string, revision: number) =>
    request<Campaign>('POST', `${asset(id, assetId)}/approval`, { revision }),
  launch: (id: string) => request<Campaign>('POST', `${campaign(id)}/launch`, { confirmed: true }),

  audit: (query: AuditQuery) => {
    const params = new URLSearchParams()
    for (const [key, value] of Object.entries(query)) {
      if (value !== undefined && value !== '') params.set(key, String(value))
    }
    return request<AuditPage>('GET', `/audit?${params}`)
  },
  auditUsers: () => request<User[]>('GET', '/audit/users'),
}

export function messageOf(error: unknown): string {
  return error instanceof Error ? error.message : 'Something went wrong. Try again.'
}
