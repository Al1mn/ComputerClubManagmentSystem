import { useCallback, useEffect, useState } from 'react'
import { get } from '../api/client'

export function usePolling(path, interval) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [version, setVersion] = useState(0)
  const refresh = useCallback(() => setVersion((v) => v + 1), [])

  useEffect(() => {
    if (!path) return
    const controller = new AbortController()
    let busy = false
    async function poll() {
      if (document.hidden || busy) return
      busy = true
      try {
        const result = await get(path, controller.signal)
        if (!controller.signal.aborted) {
          setData(result)
          setError('')
        }
      } catch (err) {
        if (!controller.signal.aborted) setError(err.message)
      } finally {
        busy = false
      }
    }
    poll()
    const timer = setInterval(poll, interval)
    document.addEventListener('visibilitychange', poll)
    return () => {
      controller.abort()
      clearInterval(timer)
      document.removeEventListener('visibilitychange', poll)
    }
  }, [path, interval, version])
  return { data, error, refresh }
}
