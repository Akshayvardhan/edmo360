import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useToast } from '../../components/Toasts'
import { api } from '../../lib/api'
import { byChannelOrder } from '../../lib/channels'
import { estimateRegistrations, parseBudget, planTotals } from '../../lib/plan'
import type { Channel, Recommendation } from '../../lib/types'
import { useCampaign } from './CampaignLayout'

type Edit = { budget: string; selected: boolean }
type Edits = Partial<Record<Channel, Edit>>

export interface EditableChannel extends Recommendation {
  budgetText: string
  invalid: boolean
}

const SAVE_DELAY = 600

/**
 * Budget editing with instant totals. Typed values stay local until they are valid and typing pauses,
 * then they are saved one request at a time, so an older answer cannot overwrite a newer one.
 */
export function usePlanEditor() {
  const { campaign, setCampaign } = useCampaign()
  const toast = useToast()
  const [edits, setEdits] = useState<Edits>({})
  const [saving, setSaving] = useState(false)
  const latest = useRef(edits)
  const queue = useRef<Promise<unknown>>(Promise.resolve())
  latest.current = edits

  const channels = useMemo<EditableChannel[]>(() => byChannelOrder(campaign.plan.channels).map((channel) => {
    const edit = edits[channel.channel]
    const budgetText = edit?.budget ?? String(channel.budget)
    const parsed = parseBudget(budgetText)
    const budget = parsed ?? channel.budget
    const estimate = estimateRegistrations(budget, channel.costPerRegistration)
    return {
      ...channel,
      budgetText,
      invalid: parsed === null,
      budget,
      selected: edit?.selected ?? channel.selected,
      estimatedRegistrations: estimate,
      goalContribution: (estimate / campaign.brief.registrationGoal) * 100,
    }
  }), [campaign, edits])

  const save = useCallback(() => {
    queue.current = queue.current.then(async () => {
      const sent = latest.current
      const items = Object.entries(sent).flatMap(([channel, edit]) => {
        const budget = parseBudget(edit.budget)
        return budget === null ? [] : [{ channel: channel as Channel, budget, selected: edit.selected }]
      })
      if (items.length === 0) return true
      setSaving(true)
      try {
        setCampaign(await api.updatePlan(campaign.id, items))
        // Drop only what was saved. Anything typed meanwhile is a new object and stays.
        setEdits((current) => Object.fromEntries(Object.entries(current).filter(([channel, edit]) =>
          edit !== sent[channel as Channel] || parseBudget(edit.budget) === null)))
        return true
      } catch (error) {
        toast.error(error)
        return false
      } finally {
        setSaving(false)
      }
    })
    return queue.current as Promise<boolean>
  }, [campaign.id, setCampaign, toast])

  useEffect(() => {
    if (Object.keys(edits).length === 0) return
    const timer = window.setTimeout(save, SAVE_DELAY)
    return () => window.clearTimeout(timer)
  }, [edits, save])

  // Leaving the page must not lose the last keystrokes.
  const saveOnLeave = useRef(save)
  saveOnLeave.current = save
  useEffect(() => () => {
    if (Object.keys(latest.current).length > 0) void saveOnLeave.current()
  }, [])

  const edit = (channel: EditableChannel, change: Partial<Edit>) =>
    setEdits((current) => ({
      ...current,
      [channel.channel]: { budget: channel.budgetText, selected: channel.selected, ...change },
    }))

  return {
    channels,
    totals: planTotals(channels, campaign.brief.paidBudget, campaign.brief.registrationGoal),
    locked: campaign.status !== 'PLANNING',
    dirty: Object.keys(edits).length > 0 || saving,
    hasInvalid: channels.some((channel) => channel.invalid),
    setBudget: (channel: EditableChannel, budget: string) => edit(channel, { budget }),
    setSelected: (channel: EditableChannel, selected: boolean) => edit(channel, { selected }),
    /** Saves now. Resolves to false when the server refused. */
    flush: save,
  }
}
