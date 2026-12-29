import type { AssetCopy, Check, ClaimRule, ComplianceRules } from './types'

/**
 * Live feedback while someone edits. It applies the limits and patterns the server sends, so there is one rule book.
 * The server runs its own checks at approval and launch, and those decide.
 */
export function checkAsset(format: string, copy: AssetCopy, rules: ComplianceRules): Check[] {
  const limits = rules.limits[format]
  if (!limits) return []
  const isForm = copy.formFields !== null
  const owner = format === 'GOOGLE_SEARCH' ? "Google's" : 'the'
  const checks = [
    checkText('HEADLINE', 'Headline', copy.headline, limits.headline, owner, true),
    checkText('PRIMARY_TEXT', 'Primary text', copy.primaryText, limits.primaryText, owner, !isForm),
    checkText('DESCRIPTION', 'Description', copy.description, limits.description, owner, !isForm),
    checkText('CALL_TO_ACTION', 'Call to action', copy.callToAction, limits.callToAction, owner, true),
  ]
  const texts = [copy.headline, copy.primaryText, copy.description, copy.callToAction, ...copy.benefits,
    ...(copy.formFields ?? []).map((field) => field.label)]
  const negated = new RegExp(rules.negatedClaim, 'g')
  const searchable = texts.map((text) => normalize(text).replace(negated, ' '))
  checks.push(...rules.claims.map((rule) => checkClaim(rule, searchable, 'FAILED')))
  checks.push(...rules.cautions.map((rule) => checkClaim(rule, searchable, 'WARNING')))
  if (copy.formFields) checks.push(checkConsent(copy, rules), checkFields(copy, rules))
  return checks
}

export const textLength = (text: string) => [...text.trim()].length

function checkText(code: string, label: string, value: string, limit: number, owner: string, required: boolean): Check {
  const length = textLength(value)
  const name = label.toLowerCase()
  if (length === 0) {
    return required
      ? failed(code, label, `The ${name} is empty.`, `Write a ${name} of up to ${limit} characters.`)
      : passed(code, label, 'Optional, left empty')
  }
  if (length > limit) {
    const extra = length - limit
    return failed(code, label, `${length}/${limit} characters. Your ${name} exceeds ${owner} ${limit}-character limit.`,
      `Remove at least ${extra} ${extra === 1 ? 'character' : 'characters'}.`)
  }
  return passed(code, label, `${length}/${limit} characters`)
}

function checkClaim(rule: ClaimRule, texts: string[], status: 'FAILED' | 'WARNING'): Check {
  for (const text of texts) {
    for (const pattern of rule.patterns) {
      const match = text.match(new RegExp(pattern))
      if (match) {
        return { code: rule.code, label: rule.label, status, recommendation: rule.recommendation,
          message: `${rule.message} Found: "${match[0].trim()}".` }
      }
    }
  }
  return passed(rule.code, rule.label, 'No issues found')
}

function checkConsent(copy: AssetCopy, rules: ComplianceRules): Check {
  const present = copy.formFields?.some(
    (field) => field.key === rules.form.consentKey && field.type === 'CHECKBOX' && field.required)
  return present
    ? passed('EMAIL_CONSENT', 'Email consent', 'Required consent checkbox is present')
    : failed('EMAIL_CONSENT', 'Email consent', 'The form has no required email marketing consent checkbox.',
      'Add the email consent field and keep it required.')
}

function checkFields(copy: AssetCopy, rules: ComplianceRules): Check {
  const fields = copy.formFields ?? []
  const keys = fields.map((field) => field.key)
  const repeated = fields.find((field, index) => keys.indexOf(field.key) !== index)
  let problem = ''
  if (fields.some((field) => !field.label.trim())) problem = 'A form field has no label.'
  else if (repeated) problem = `"${repeated.label}" appears more than once.`
  else if (!fields.some((field) => field.key === rules.form.emailKey && field.type === 'EMAIL' && field.required)) {
    problem = 'The form has no required email field, so registrants cannot be contacted.'
  }
  return problem
    ? failed('FORM_FIELDS', 'Form fields', problem, 'Fix the field and save the form.')
    : passed('FORM_FIELDS', 'Form fields', `${fields.length} valid fields`)
}

/** Same steps as ComplianceChecker.normalize on the server. */
function normalize(text: string) {
  return text.normalize('NFKC')
    .replace(/[\u00AD\u200B-\u200F\u2060\uFEFF]/g, '')
    .replace(/[\u2018\u2019\u02BC]/g, "'")
    .replace(/[\s_*\u2010-\u2015-]+/g, ' ')
    .toLowerCase()
    .trim()
}

const passed = (code: string, label: string, message: string): Check =>
  ({ code, label, status: 'PASSED', message, recommendation: null })
const failed = (code: string, label: string, message: string, recommendation: string): Check =>
  ({ code, label, status: 'FAILED', message, recommendation })
