import { Bar, BarChart, CartesianGrid, Cell, LabelList, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { CHANNELS } from '../lib/channels'
import { count, money } from '../lib/format'
import type { CampaignListItem, ChannelTotal } from '../lib/types'

const AXIS = { fontSize: 12, fill: '#69708c' }
const TOOLTIP = {
  contentStyle: { borderRadius: 6, border: '1px solid #c9cddc', fontSize: 13, padding: '8px 12px' },
  labelStyle: { fontWeight: 600, color: '#141c3a' },
  itemStyle: { color: '#4a5272', padding: 0 },
  cursor: { fill: '#f7f8fb' },
}
const ESTIMATE = '#4f46e5'
const GOAL = '#c9cddc'

const shorten = (text: string, length: number) => (text.length > length ? `${text.slice(0, length - 1).trimEnd()}…` : text)

/** Estimated registrations next to the goal for each campaign. */
export function GoalChart({ campaigns }: { campaigns: CampaignListItem[] }) {
  const rows = campaigns.map((c) => ({ title: c.title, estimate: c.estimatedRegistrations, goal: c.registrationGoal }))
  return (
    <figure>
      <figcaption className="mb-3 flex gap-4 text-[13px] text-ink-2">
        <span className="inline-flex items-center gap-1.5"><span className="size-2.5 rounded-sm" style={{ background: ESTIMATE }} />Estimated registrations</span>
        <span className="inline-flex items-center gap-1.5"><span className="size-2.5 rounded-sm" style={{ background: GOAL }} />Goal</span>
      </figcaption>
      <ResponsiveContainer width="100%" height={Math.max(150, rows.length * 58 + 28)}>
        <BarChart data={rows} layout="vertical" barGap={2} barSize={13} margin={{ left: 0, right: 40, top: 0, bottom: 0 }}>
          <CartesianGrid horizontal={false} stroke="#e3e5ee" />
          <XAxis type="number" tick={AXIS} axisLine={false} tickLine={false} tickFormatter={count} />
          <YAxis type="category" dataKey="title" width={150} tick={{ ...AXIS, fill: '#4a5272' }} axisLine={false} tickLine={false}
            tickFormatter={(title: string) => shorten(title, 40)} />
          <Tooltip {...TOOLTIP} formatter={(value) => count(Number(value))} />
          <Bar dataKey="estimate" name="Estimated registrations" fill={ESTIMATE} radius={[0, 4, 4, 0]} isAnimationActive={false}>
            <LabelList dataKey="estimate" position="right" fontSize={12} fill="#141c3a" />
          </Bar>
          <Bar dataKey="goal" name="Goal" fill={GOAL} radius={[0, 4, 4, 0]} isAnimationActive={false} />
        </BarChart>
      </ResponsiveContainer>
    </figure>
  )
}

export function ChannelChart({ channels, measure }: { channels: ChannelTotal[]; measure: 'budget' | 'estimatedRegistrations' }) {
  const format = measure === 'budget' ? money : count
  const rows = channels.filter((c) => c.campaigns > 0)
    .map((c) => ({ ...c, name: CHANNELS[c.channel].label }))
    .sort((a, b) => b[measure] - a[measure])
  return (
    <ResponsiveContainer width="100%" height={rows.length * 40 + 8}>
      <BarChart data={rows} layout="vertical" barSize={18} margin={{ left: 0, right: 64, top: 0, bottom: 0 }}>
        <XAxis type="number" hide />
        <YAxis type="category" dataKey="name" width={136} tick={{ ...AXIS, fill: '#4a5272' }} axisLine={false} tickLine={false} />
        <Tooltip {...TOOLTIP} formatter={(value) => format(Number(value))} />
        <Bar dataKey={measure} name={measure === 'budget' ? 'Budget' : 'Estimated registrations'} radius={[0, 4, 4, 0]} isAnimationActive={false}>
          {rows.map((row) => <Cell key={row.channel} fill={CHANNELS[row.channel].color} />)}
          <LabelList dataKey={measure} position="right" fontSize={12} fill="#141c3a" formatter={(value) => format(Number(value))} />
        </Bar>
      </BarChart>
    </ResponsiveContainer>
  )
}
