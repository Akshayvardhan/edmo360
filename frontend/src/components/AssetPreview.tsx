import { Image as ImageIcon } from 'lucide-react'
import { EVENT_TYPES, eventDateLong, eventTime } from '../lib/format'
import type { AssetCopy, Brief, Channel, FormField } from '../lib/types'

interface PreviewProps {
  copy: AssetCopy
  brief: Brief
}

/** Shows an asset roughly as a prospect would see it. These are neutral mock-ups, not platform screenshots. */
export function AssetPreview({ type, channel, copy, brief, form }: PreviewProps & {
  type: 'AD' | 'LANDING_PAGE' | 'REGISTRATION_FORM'
  channel: Channel | null
  /** The campaign's registration form, embedded in the landing page. */
  form?: AssetCopy
}) {
  if (type === 'LANDING_PAGE') return <LandingPage copy={copy} brief={brief} form={form} />
  if (type === 'REGISTRATION_FORM') return <div className="mx-auto max-w-md"><FormCard form={copy} /></div>
  switch (channel) {
    case 'GOOGLE_SEARCH': return <SearchAd copy={copy} />
    case 'EMAIL': return <EmailMessage copy={copy} />
    case 'RETARGETING': return <DisplayAd copy={copy} />
    default: return <SocialPost copy={copy} brief={brief} sponsored={channel !== 'ORGANIC_SOCIAL'} />
  }
}

function Sender({ note }: { note: string }) {
  return (
    <div className="flex items-center gap-2.5">
      <Crest />
      <div className="text-sm leading-tight">
        <p className="font-semibold">Connected University</p>
        <p className="mt-0.5 text-xs text-ink-3">{note}</p>
      </div>
    </div>
  )
}

function Crest({ className = 'size-9' }: { className?: string }) {
  return (
    <svg viewBox="0 0 36 36" className={`${className} shrink-0`} aria-hidden>
      <path d="M18 2 32 7v11c0 8-6 13.5-14 16C10 31.5 4 26 4 18V7z" fill="#1c2a5e" />
      <path d="M11 13.5c3-1 5-.8 7 .8 2-1.6 4-1.8 7-.8v9c-3-1-5-.8-7 .8-2-1.6-4-1.8-7-.8z" fill="none" stroke="#fff" strokeWidth="1.6" />
      <path d="M18 14.3v9" stroke="#fff" strokeWidth="1.6" />
    </svg>
  )
}

function SearchAd({ copy }: { copy: AssetCopy }) {
  return (
    <div className="mx-auto max-w-xl rounded-md border border-line bg-white p-5">
      <p className="text-xs font-semibold">Sponsored</p>
      <div className="mt-2 flex items-center gap-2.5">
        <Crest className="size-7" />
        <p className="text-[13px] leading-tight">Connected University<br /><span className="text-ink-3">www.connected.example.edu</span></p>
      </div>
      <p className="mt-2 text-xl break-words text-[#1a3fae]">{copy.headline}</p>
      <p className="mt-1 text-sm break-words text-ink-2">{copy.description} {copy.primaryText}</p>
      <p className="mt-2 text-sm text-[#1a3fae]">{copy.callToAction}</p>
    </div>
  )
}

function SocialPost({ copy, brief, sponsored }: PreviewProps & { sponsored: boolean }) {
  return (
    <div className="mx-auto max-w-md overflow-hidden rounded-md border border-line bg-white">
      <div className="p-4 pb-3"><Sender note={sponsored ? 'Sponsored' : 'Just now'} /></div>
      <p className="px-4 pb-3 text-sm break-words whitespace-pre-line">{copy.primaryText}</p>
      <EventArt brief={brief} />
      <div className="flex items-center justify-between gap-3 bg-wash p-4">
        <div className="min-w-0">
          <p className="font-semibold break-words">{copy.headline}</p>
          <p className="mt-0.5 text-[13px] break-words text-ink-2">{copy.description}</p>
        </div>
        <span className="shrink-0 rounded bg-line px-3 py-1.5 text-[13px] font-semibold">{copy.callToAction}</span>
      </div>
    </div>
  )
}

function DisplayAd({ copy }: { copy: AssetCopy }) {
  return (
    <div className="mx-auto w-full max-w-[320px] overflow-hidden rounded-md border border-line bg-white">
      <div className="bg-[#1c2a5e] p-5 text-white">
        <Crest />
        <p className="mt-5 text-xl leading-tight font-semibold break-words">{copy.headline}</p>
        <p className="mt-2 text-sm break-words text-white/80">{copy.primaryText}</p>
      </div>
      <div className="p-5">
        <p className="text-[13px] break-words text-ink-2">{copy.description}</p>
        <span className="mt-4 block rounded bg-accent px-3 py-2 text-center text-sm font-semibold text-white">{copy.callToAction}</span>
      </div>
    </div>
  )
}

function EmailMessage({ copy }: { copy: AssetCopy }) {
  return (
    <div className="mx-auto max-w-xl rounded-md border border-line bg-white">
      <div className="border-b border-line p-5">
        <p className="text-lg font-semibold break-words">{copy.headline}</p>
        <p className="mt-0.5 text-[13px] break-words text-ink-3">{copy.description}</p>
        <div className="mt-4"><Sender note="admissions@example.edu" /></div>
      </div>
      <div className="p-5 text-sm leading-relaxed">
        <p className="break-words whitespace-pre-line">{copy.primaryText}</p>
        <span className="mt-5 inline-block rounded bg-[#1c2a5e] px-4 py-2 font-semibold text-white">{copy.callToAction}</span>
        <p className="mt-6 border-t border-line pt-4 text-xs text-ink-3">You receive this email because you asked about our programs. Unsubscribe at any time.</p>
      </div>
    </div>
  )
}

function EventArt({ brief }: { brief: Brief }) {
  return (
    <div className="flex aspect-[2/1] flex-col justify-between bg-[#1c2a5e] p-5 text-white">
      <ImageIcon size={18} className="opacity-50" aria-hidden />
      <div>
        <p className="text-2xl leading-tight font-semibold">{brief.program}</p>
        <p className="mt-1 text-sm text-white/80">{EVENT_TYPES[brief.eventType]}, {eventDateLong(brief.eventDate)}</p>
      </div>
    </div>
  )
}

function LandingPage({ copy, brief, form }: PreviewProps & { form?: AssetCopy }) {
  return (
    <div className="overflow-hidden rounded-md border border-line bg-white [container-type:inline-size]">
      <div className="flex items-center gap-2.5 border-b border-line px-6 py-4 text-sm font-semibold">
        <Crest className="size-8" /> Connected University
      </div>
      <div className="bg-[#1c2a5e] px-6 py-10 text-white @2xl:px-10">
        <p className="max-w-[20ch] text-3xl leading-tight font-semibold break-words @2xl:text-4xl">{copy.headline}</p>
        <p className="mt-3 max-w-[56ch] break-words text-white/85">{copy.description}</p>
        <p className="mt-6 font-medium">{eventDateLong(brief.eventDate)} at {eventTime(brief.eventTime)}</p>
        <span className="mt-5 inline-block rounded bg-white px-4 py-2.5 text-sm font-semibold text-[#1c2a5e]">{copy.callToAction}</span>
      </div>
      <div className="grid gap-8 px-6 py-8 @2xl:grid-cols-[1fr_300px] @2xl:px-10">
        <div>
          <p className="text-sm leading-relaxed break-words whitespace-pre-line text-ink-2">{copy.primaryText}</p>
          {copy.benefits.length > 0 && (
            <>
              <p className="mt-6 text-lg font-semibold">Why attend</p>
              <ul className="mt-2 divide-y divide-line border-y border-line text-sm">
                {copy.benefits.map((benefit, index) => <li key={index} className="py-2.5 break-words">{benefit}</li>)}
              </ul>
            </>
          )}
        </div>
        {form && <FormCard form={form} />}
      </div>
      <p className="border-t border-line px-6 py-4 text-xs text-ink-3">Connected University is a fictional institution.</p>
    </div>
  )
}

function FormCard({ form }: { form: AssetCopy }) {
  return (
    <div className="self-start rounded-md border border-line bg-white p-5">
      <p className="text-lg font-semibold break-words">{form.headline}</p>
      <p className="mt-0.5 text-[13px] break-words text-ink-2">{form.description}</p>
      <div className="mt-4 space-y-3.5">
        {(form.formFields ?? []).map((field, index) => <PreviewField key={index} field={field} />)}
      </div>
      <span className="mt-5 block rounded bg-[#1c2a5e] px-3 py-2.5 text-center text-sm font-semibold text-white">{form.callToAction}</span>
      <p className="mt-2.5 text-xs break-words text-ink-3">{form.primaryText}</p>
    </div>
  )
}

function PreviewField({ field }: { field: FormField }) {
  if (field.type === 'CHECKBOX') {
    return (
      <div className="flex gap-2 text-[13px] leading-snug text-ink-2">
        <span className="mt-0.5 size-4 shrink-0 rounded-sm border border-line-strong" aria-hidden />
        <span className="min-w-0 break-words">{field.label}{field.required && <Required />}</span>
      </div>
    )
  }
  return (
    <div className="text-[13px] font-medium">
      <span className="break-words">{field.label}{field.required ? <Required /> : <span className="font-normal text-ink-3"> (optional)</span>}</span>
      <div className="mt-1 h-9 rounded border border-line-strong" aria-hidden />
    </div>
  )
}

const Required = () => <span className="text-bad"> *<span className="sr-only"> required</span></span>
