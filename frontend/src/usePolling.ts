import { useEffect, useEffectEvent, useRef, useState } from 'react'

export function usePolling(load: (signal: AbortSignal) => Promise<'retry' | void>, paused = false) {
  const loadPage = useEffectEvent(load)
  const refreshRef = useRef<() => void>(null)
  const [refreshing, setRefreshing] = useState(false)

  useEffect(() => {
    if (paused) {
      setRefreshing(false)
      return
    }

    const controller = new AbortController()
    const { signal } = controller
    let running = false
    let queued = false

    async function refresh(queueIfRunning = false) {
      if (signal.aborted || document.hidden) return
      if (running) {
        queued ||= queueIfRunning
        return
      }

      running = true
      setRefreshing(true)
      try {
        const result = await loadPage(signal)
        // Retry a crossed read once. Later attempts follow the regular interval.
        if (result === 'retry' && !signal.aborted && !document.hidden) await loadPage(signal)
      } finally {
        running = false
        if (!signal.aborted) {
          setRefreshing(false)
          if (queued) {
            queued = false
            void refresh()
          }
        }
      }
    }

    const refreshOnDemand = () => void refresh(true)
    refreshRef.current = refreshOnDemand
    document.addEventListener('visibilitychange', refreshOnDemand)
    const timer = window.setInterval(() => void refresh(), 2_000)
    void refresh()

    return () => {
      controller.abort()
      refreshRef.current = null
      window.clearInterval(timer)
      document.removeEventListener('visibilitychange', refreshOnDemand)
    }
  }, [paused])

  return { refreshing, refresh: () => refreshRef.current?.() }
}
