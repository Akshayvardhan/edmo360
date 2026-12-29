import { useCallback, useEffect, useState } from 'react'

/** Loads data for a page. Pass a stable `load` function: it runs again whenever that function changes. */
export function useResource<T>(load: () => Promise<T>) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let current = true // Ignores a slow answer that arrives after a newer request started.
    setError(null)
    load().then(
      (result) => current && setData(result),
      (reason) => current && setError(reason),
    )
    return () => {
      current = false
    }
  }, [load, attempt])

  const reload = useCallback(() => setAttempt((n) => n + 1), [])
  return { data, setData, error, reload }
}
