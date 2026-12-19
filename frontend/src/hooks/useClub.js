import { useCallback, useEffect, useState } from 'react'
import { getDashboard, getFloor } from '../api/client'

export function useClub(page) {
  const [floor, setFloor] = useState(null)
  const [dashboard, setDashboard] = useState(null)
  const [error, setError] = useState('')
  const [now, setNow] = useState(Date.now)
  const [revision, setRevision] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    let offset = 0
    let loading = false
    let nextDashboard = 0
    async function refresh() {
      if (loading || document.hidden) return
      loading = true
      try {
        const activityDue = Date.now() >= nextDashboard
        const [map, activity] = await Promise.all([
          getFloor(controller.signal),
          activityDue ? getDashboard(page, controller.signal) : null,
        ])
        if (controller.signal.aborted) return
        offset = map.now - Date.now()
        setNow(map.now)
        setFloor(map)
        if (activity) {
          setDashboard(activity)
          nextDashboard = Date.now() + 9500
        }
        setError('')
      } catch (err) {
        if (!controller.signal.aborted) setError(err.message)
      } finally {
        loading = false
      }
    }
    refresh()
    const polling = setInterval(refresh, 5000)
    const clock = setInterval(() => setNow(Date.now() + offset), 1000)
    document.addEventListener('visibilitychange', refresh)
    return () => {
      controller.abort()
      clearInterval(polling)
      clearInterval(clock)
      document.removeEventListener('visibilitychange', refresh)
    }
  }, [page, revision])

  const reload = useCallback(() => setRevision((r) => r + 1), [])
  return { floor, dashboard, now, error, reload }
}
