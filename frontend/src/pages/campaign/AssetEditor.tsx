import { AlertTriangle, CheckCircle2, Plus, RefreshCw, Trash2, XCircle } from 'lucide-react'
import { useEffect, useMemo, useState } from 'react'
import { AssetPreview } from '../../components/AssetPreview'
import { ReviewPill } from '../../components/campaign-ui'
import { Button, cx, Dialog, Field, inputStyle, Notice, Panel } from '../../components/ui'
import { api } from '../../lib/api'
import { checkAsset, textLength } from '../../lib/compliance'
import { fieldNames, plural, timestamp } from '../../lib/format'
import type { Asset, AssetCopy, Check, ComplianceRules, FieldType, FormField } from '../../lib/types'
import { useCampaign } from './CampaignLayout'

const copyOf = (asset: Asset): AssetCopy => ({
  headline: asset.headline,
  primaryText: asset.primaryText,
  description: asset.description,
  callToAction: asset.callToAction,
  benefits: asset.benefits,
  formFields: asset.formFields,
})

/** Mounted again for each revision, so its state always starts from the saved copy. */
export function AssetEditor({ asset, rules, onUnsavedChange, onApproved, onKeepOpen }: {
  asset: Asset
  rules: ComplianceRules
  onUnsavedChange: (unsaved: boolean) => void
  onApproved: () => void
  onKeepOpen: () => void
}) {
  const { campaign, run } = useCampaign()
  const [copy, setCopy] = useState(() => copyOf(asset))
  const [preview, setPreview] = useState(campaign.status === 'LAUNCHED')
  const [busy, setBusy] = useState<'save' | 'approve' | 'regenerate' | null>(null)
  const [confirmingRegenerate, setConfirmingRegenerate] = useState(false)

  const readOnly = campaign.status !== 'IN_REVIEW'
  const unsaved = JSON.stringify(copy) !== JSON.stringify(copyOf(asset))
  const format = asset.channel ?? asset.type
  const checks = useMemo(() => (unsaved ? checkAsset(format, copy, rules) : asset.checks), [unsaved, format, copy, rules, asset.checks])
  const failures = checks.filter((check) => check.status === 'FAILED').length
  const names = fieldNames(asset.type, asset.channel)
  const limits = rules.limits[format]!

  useEffect(() => onUnsavedChange(unsaved), [unsaved, onUnsavedChange])

  const set = <K extends keyof AssetCopy>(field: K, value: AssetCopy[K]) => setCopy((previous) => ({ ...previous, [field]: value }))

  async function act(kind: NonNullable<typeof busy>, action: () => Promise<typeof campaign>, success: string) {
    onKeepOpen()
    setBusy(kind)
    const done = await run(action, success)
    setBusy(null)
    return done
  }
  const regenerate = () => {
    setConfirmingRegenerate(false)
    void act('regenerate', () => api.regenerateAsset(campaign.id, asset.id), `New draft of the ${asset.name}`)
  }

  const textField = (field: 'headline' | 'primaryText' | 'description' | 'callToAction', label: string, rows: number) => {
    const length = textLength(copy[field])
    const over = length > limits[field]
    const code = { headline: 'HEADLINE', primaryText: 'PRIMARY_TEXT', description: 'DESCRIPTION', callToAction: 'CALL_TO_ACTION' }[field]
    const check = checks.find((item) => item.code === code)
    return (
      <Field label={label} error={check?.status === 'FAILED' ? `${check.message} ${check.recommendation}` : undefined}
        aside={<span className={cx('text-[13px] tabular-nums', over ? 'font-medium text-bad' : 'text-ink-3')}>{length}/{limits[field]}</span>}>
        {(control) => rows > 1
          ? <textarea {...control} rows={rows} value={copy[field]} disabled={readOnly} onChange={(e) => set(field, e.target.value)} />
          : <input {...control} value={copy[field]} disabled={readOnly} onChange={(e) => set(field, e.target.value)} />}
      </Field>
    )
  }

  return (
    <div className="grid min-w-0 items-start gap-5 xl:grid-cols-[minmax(0,1fr)_300px]">
      <Panel>
        <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <h2 className="text-base">{asset.name}</h2>
            <ReviewPill state={asset.state} />
          </div>
          <div className="flex rounded-md border border-line p-0.5" role="group" aria-label="View">
            {[false, true].map((value) => (
              <button key={String(value)} type="button" aria-pressed={preview === value} onClick={() => setPreview(value)}
                className={cx('rounded px-3 py-1 text-[13px] font-medium', preview === value ? 'bg-ink text-white' : 'text-ink-2')}>
                {value ? 'Preview' : readOnly ? 'Copy' : 'Edit'}
              </button>
            ))}
          </div>
        </div>

        {preview ? (
          <div className="rounded-md bg-wash p-3 sm:p-6">
            <AssetPreview type={asset.type} channel={asset.channel} copy={copy} brief={campaign.brief}
              form={campaign.assets.find((item) => item.type === 'REGISTRATION_FORM')} />
          </div>
        ) : (
          <div className="space-y-5">
            <dl className="grid gap-x-4 gap-y-1.5 rounded-md bg-wash px-4 py-3 text-[13px] sm:grid-cols-[76px_1fr]">
              <dt className="text-ink-3">Objective</dt><dd>{asset.objective}</dd>
              <dt className="text-ink-3">Audience</dt><dd>{asset.audience}</dd>
            </dl>
            {textField('headline', names.headline, 1)}
            {textField('description', names.description, 2)}
            {textField('primaryText', names.primaryText, asset.channel === 'EMAIL' ? 11 : asset.type === 'LANDING_PAGE' ? 8 : 3)}
            {asset.type === 'LANDING_PAGE' && <BenefitsEditor benefits={copy.benefits} disabled={readOnly} onChange={(benefits) => set('benefits', benefits)} />}
            {copy.formFields && <FormFieldsEditor fields={copy.formFields} disabled={readOnly} consentKey={rules.form.consentKey} onChange={(fields) => set('formFields', fields)} />}
            {textField('callToAction', 'Call to action', 1)}
          </div>
        )}

        {!readOnly && (
          <div className="mt-6 flex flex-wrap items-center justify-between gap-2 border-t border-line pt-5">
            <Button variant="quiet" icon={RefreshCw} busy={busy === 'regenerate'} disabled={busy !== null}
              onClick={() => (unsaved || asset.revision > 1 || asset.state === 'APPROVED' ? setConfirmingRegenerate(true) : regenerate())}>Regenerate</Button>
            <div className="flex flex-wrap gap-2">
              {unsaved && <Button onClick={() => setCopy(copyOf(asset))} disabled={busy !== null}>Discard</Button>}
              {unsaved ? (
                <Button variant="primary" busy={busy === 'save'} disabled={busy !== null}
                  onClick={() => act('save', () => api.editAsset(campaign.id, asset.id, asset.revision, copy), 'Changes saved')}>Save changes</Button>
              ) : asset.state !== 'APPROVED' && (
                <Button variant="primary" busy={busy === 'approve'} disabled={busy !== null || failures > 0}
                  title={failures > 0 ? 'Fix the failed checks first' : undefined}
                  onClick={async () => { if (await act('approve', () => api.approveAsset(campaign.id, asset.id, asset.revision), `${asset.name} approved`)) onApproved() }}>
                  Approve
                </Button>
              )}
            </div>
          </div>
        )}
        <p className="mt-4 text-[13px] text-ink-3">
          Revision {asset.revision}, last draft from {asset.generator === 'LLM' ? 'the AI model' : 'a template'}.
          {asset.approvedAt && ` Approved by ${asset.approvedBy} on ${timestamp(asset.approvedAt)}.`}
        </p>
      </Panel>

      <CompliancePanel checks={checks} live={unsaved} names={names} />

      <Dialog open={confirmingRegenerate} onClose={() => setConfirmingRegenerate(false)} title="Replace this copy?" footer={
        <><Button onClick={() => setConfirmingRegenerate(false)}>Keep this copy</Button><Button variant="primary" onClick={regenerate}>Regenerate</Button></>
      }>
        <p className="text-sm text-ink-2">A new draft replaces the current text{unsaved && ', including your unsaved changes'}. {asset.state === 'APPROVED' && 'The asset will need approval again.'}</p>
      </Dialog>
    </div>
  )
}

const CHECK_ICONS = {
  FAILED: { icon: XCircle, color: 'text-bad', label: 'Failed' },
  WARNING: { icon: AlertTriangle, color: 'text-warn', label: 'Warning' },
  PASSED: { icon: CheckCircle2, color: 'text-good', label: 'Passed' },
}

function CompliancePanel({ checks, live, names }: { checks: Check[]; live: boolean; names: ReturnType<typeof fieldNames> }) {
  const by = (status: Check['status']) => checks.filter((check) => check.status === status)
  const failed = by('FAILED')
  const labels: Record<string, string> = { HEADLINE: names.headline, PRIMARY_TEXT: names.primaryText, DESCRIPTION: names.description }
  return (
    <Panel title="Compliance" note={live ? 'Live results for your unsaved changes' : 'Checked by the server'} className="xl:sticky xl:top-8">
      <div role="status">
        {failed.length > 0
          ? <Notice tone="bad" icon={XCircle} title={`${plural(failed.length, 'check')} failed`}>Approval is blocked until this is fixed.</Notice>
          : <Notice tone="good" icon={CheckCircle2} title="All mandatory checks pass" />}
      </div>
      <ul className="mt-4 divide-y divide-line text-sm">
        {[...failed, ...by('WARNING'), ...by('PASSED')].map((check) => {
          const { icon: Icon, color, label } = CHECK_ICONS[check.status]
          return (
            <li key={check.code} className="flex gap-2 py-2.5">
              <Icon size={15} className={cx('mt-0.5 shrink-0', color)} aria-hidden />
              <div className="min-w-0">
                <p className="font-medium">{labels[check.code] ?? check.label}<span className="sr-only">: {label}</span></p>
                <p className="text-[13px] break-words text-ink-2">{check.message}</p>
                {check.recommendation && <p className="mt-1 text-[13px]"><span className="font-medium">Fix: </span>{check.recommendation}</p>}
              </div>
            </li>
          )
        })}
      </ul>
    </Panel>
  )
}

function BenefitsEditor({ benefits, disabled, onChange }: { benefits: string[]; disabled: boolean; onChange: (benefits: string[]) => void }) {
  return (
    <fieldset disabled={disabled}>
      <legend className="mb-1.5 text-sm font-medium">Benefits of attending</legend>
      <ul className="space-y-2">
        {benefits.map((benefit, index) => (
          <li key={index} className="flex gap-2">
            <input aria-label={`Benefit ${index + 1}`} value={benefit} maxLength={200} className={inputStyle()}
              onChange={(e) => onChange(benefits.map((item, i) => (i === index ? e.target.value : item)))} />
            {!disabled && <Button variant="quiet" aria-label={`Remove benefit ${index + 1}`} icon={Trash2} onClick={() => onChange(benefits.filter((_, i) => i !== index))} />}
          </li>
        ))}
      </ul>
      {!disabled && benefits.length < 8 && <Button small icon={Plus} className="mt-2" onClick={() => onChange([...benefits, ''])}>Add benefit</Button>}
    </fieldset>
  )
}

const FIELD_TYPES: Record<FieldType, string> = { TEXT: 'Text', EMAIL: 'Email', PHONE: 'Phone', CHECKBOX: 'Checkbox' }
const CONSENT_LABEL = 'I agree to receive emails about this event and related programs. I can unsubscribe at any time.'

function FormFieldsEditor({ fields, disabled, consentKey, onChange }: {
  fields: FormField[]
  disabled: boolean
  consentKey: string
  onChange: (fields: FormField[]) => void
}) {
  const update = (index: number, change: Partial<FormField>) => onChange(fields.map((field, i) => (i === index ? { ...field, ...change } : field)))
  const hasConsent = fields.some((field) => field.key === consentKey)
  const addField = () => {
    let number = fields.length + 1
    while (fields.some((field) => field.key === `field${number}`)) number++
    onChange([...fields, { key: `field${number}`, label: '', type: 'TEXT', required: false }])
  }
  return (
    <fieldset disabled={disabled}>
      <legend className="mb-1.5 text-sm font-medium">Form fields</legend>
      <ul className="divide-y divide-line rounded-md border border-line">
        {fields.map((field, index) => {
          const name = field.label || `field ${index + 1}`
          return (
            <li key={field.key} className="flex flex-wrap items-center gap-x-3 gap-y-2 p-2.5">
              <input aria-label={`Label for ${name}`} value={field.label} maxLength={300} placeholder="Field label"
                onChange={(e) => update(index, { label: e.target.value })} className={cx(inputStyle(!field.label.trim()), 'min-w-48 flex-1')} />
              {/* Built-in fields keep their type, because registrations depend on it. */}
              {field.key.startsWith('field') && !disabled ? (
                <select aria-label={`Type of ${name}`} value={field.type} onChange={(e) => update(index, { type: e.target.value as FieldType })} className={cx(inputStyle(), 'w-28!')}>
                  {Object.entries(FIELD_TYPES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                </select>
              ) : <span className="w-28 px-3 text-[13px] text-ink-3">{FIELD_TYPES[field.type]}</span>}
              <label className="flex items-center gap-1.5 text-[13px] text-ink-2">
                <input type="checkbox" checked={field.required} onChange={(e) => update(index, { required: e.target.checked })} className="size-4 accent-accent" aria-label={`${name} is required`} />
                Required
              </label>
              {!disabled && <Button small variant="quiet" icon={Trash2} aria-label={`Remove ${name}`} onClick={() => onChange(fields.filter((_, i) => i !== index))} />}
            </li>
          )
        })}
      </ul>
      {!disabled && (
        <div className="mt-2 flex flex-wrap gap-2">
          {fields.length < 15 && <Button small icon={Plus} onClick={addField}>Add field</Button>}
          {!hasConsent && <Button small icon={Plus} onClick={() => onChange([...fields, { key: consentKey, label: CONSENT_LABEL, type: 'CHECKBOX', required: true }])}>Add email consent</Button>}
        </div>
      )}
    </fieldset>
  )
}
