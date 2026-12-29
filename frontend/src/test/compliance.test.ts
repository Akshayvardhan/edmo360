import { describe, expect, it } from 'vitest'
import { checkAsset } from '../lib/compliance'
import type { AssetCopy, FormField } from '../lib/types'
import { CLAIM_CASES, RULES } from './fixtures'

const ad: AssetCopy = { headline: 'Online MBA Webinar', primaryText: 'Costs explained.', description: 'Free webinar.', callToAction: 'Register', benefits: [], formFields: null }
const failures = (format: string, copy: AssetCopy) =>
  checkAsset(format, copy, RULES).filter((check) => check.status === 'FAILED').map((check) => check.code)

const EMAIL: FormField = { key: 'email', label: 'Email', type: 'EMAIL', required: true }
const CONSENT: FormField = { key: 'emailConsent', label: 'I agree to receive emails', type: 'CHECKBOX', required: true }

describe('compliance checks', () => {
  it.each(CLAIM_CASES)('agrees with the server on "$text"', ({ text, rule }) => {
    expect(failures('LANDING_PAGE', { ...ad, primaryText: text })).toEqual(rule ? [rule] : [])
  })

  it('allows a 30-character Google headline and rejects 31', () => {
    expect(failures('GOOGLE_SEARCH', { ...ad, headline: 'x'.repeat(30) })).toEqual([])
    expect(failures('GOOGLE_SEARCH', { ...ad, headline: 'x'.repeat(31) })).toEqual(['HEADLINE'])
  })

  it('allows a 90-character Google description and rejects 91', () => {
    expect(failures('GOOGLE_SEARCH', { ...ad, description: 'x'.repeat(90) })).toEqual([])
    expect(failures('GOOGLE_SEARCH', { ...ad, description: 'x'.repeat(91) })).toEqual(['DESCRIPTION'])
  })

  it('requires a mandatory email consent checkbox', () => {
    const form = (...formFields: FormField[]) => failures('REGISTRATION_FORM', { ...ad, formFields })
    expect(form(EMAIL, CONSENT)).toEqual([])
    expect(form(EMAIL)).toEqual(['EMAIL_CONSENT'])
    expect(form(EMAIL, { ...CONSENT, required: false })).toEqual(['EMAIL_CONSENT'])
  })
})
