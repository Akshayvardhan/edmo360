import { AlertCircle, CheckCircle2, X } from 'lucide-react'
import { createContext, type ReactNode, useCallback, useContext, useMemo, useState } from 'react'
import { ApiError, messageOf } from '../lib/api'

interface Toast {
  id: number
  kind: 'success' | 'error'
  message: string
  reasons: string[]
}

interface Toaster {
  success(message: string): void
  error(error: unknown): void
}

const ToastContext = createContext<Toaster | null>(null)
let nextId = 1

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])
  const dismiss = useCallback((id: number) => setToasts((all) => all.filter((toast) => toast.id !== id)), [])

  const toaster = useMemo<Toaster>(() => {
    const show = (toast: Omit<Toast, 'id'>, milliseconds: number) => {
      const id = nextId++
      setToasts((all) => [...all.slice(-1), { ...toast, id }])
      window.setTimeout(() => dismiss(id), milliseconds)
    }
    return {
      success: (message) => show({ kind: 'success', message, reasons: [] }, 4000),
      error: (error) => show({
        kind: 'error', message: messageOf(error), reasons: error instanceof ApiError ? error.reasons : [],
      }, 9000),
    }
  }, [dismiss])

  return (
    <ToastContext value={toaster}>
      {children}
      <div aria-live="polite" className="pointer-events-none fixed inset-x-4 top-4 z-50 flex flex-col items-center gap-2">
        {toasts.map((toast) => (
          <div key={toast.id} role={toast.kind === 'error' ? 'alert' : 'status'}
            className="pointer-events-auto flex w-full max-w-sm items-start gap-2.5 rounded-md bg-ink px-4 py-3 text-sm text-white shadow-lg">
            {toast.kind === 'success'
              ? <CheckCircle2 size={17} className="mt-0.5 shrink-0 text-[#6ee7a8]" aria-hidden />
              : <AlertCircle size={17} className="mt-0.5 shrink-0 text-[#ff9b93]" aria-hidden />}
            <div className="min-w-0 flex-1">
              <p>{toast.message}</p>
              {toast.reasons.length > 0 && (
                <ul className="mt-1 space-y-0.5 text-[13px] text-white/75">
                  {toast.reasons.map((reason) => <li key={reason}>{reason}</li>)}
                </ul>
              )}
            </div>
            <button type="button" aria-label="Dismiss" onClick={() => dismiss(toast.id)} className="rounded p-0.5 text-white/60 hover:text-white">
              <X size={15} aria-hidden />
            </button>
          </div>
        ))}
      </div>
    </ToastContext>
  )
}

export function useToast() {
  const toaster = useContext(ToastContext)
  if (!toaster) throw new Error('useToast needs a ToastProvider')
  return toaster
}
