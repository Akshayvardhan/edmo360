import { Briefcase, type LucideIcon, Mail, MessagesSquare, RotateCcw, Search, Share2 } from 'lucide-react'
import type { Channel } from './types'

/** Colors keep this order in every chart. The set was checked for color-blind separation and contrast on white. */
export const CHANNELS: Record<Channel, { label: string; color: string; icon: LucideIcon }> = {
  GOOGLE_SEARCH: { label: 'Google Search', color: '#4f46e5', icon: Search },
  META_ADS: { label: 'Meta Ads', color: '#0d9488', icon: MessagesSquare },
  LINKEDIN_ADS: { label: 'LinkedIn Ads', color: '#d97706', icon: Briefcase },
  RETARGETING: { label: 'Retargeting', color: '#db2777', icon: RotateCcw },
  EMAIL: { label: 'Email Marketing', color: '#0284c7', icon: Mail },
  ORGANIC_SOCIAL: { label: 'Organic Social Media', color: '#65a30d', icon: Share2 },
}

export const CHANNEL_ORDER = Object.keys(CHANNELS) as Channel[]

export const byChannelOrder = <T extends { channel: Channel }>(items: T[]) =>
  [...items].sort((a, b) => CHANNEL_ORDER.indexOf(a.channel) - CHANNEL_ORDER.indexOf(b.channel))
