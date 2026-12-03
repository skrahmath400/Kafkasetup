import { useCallback, useEffect, useState } from 'react'

// The saga is asynchronous, so pages reload their data every few moments
export function usePolling(load, interval = 1500) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  const refresh = useCallback(
    () =>
      load().then(
        (result) => {
          setData(result)
          setError('')
        },
        (e) => setError(e.message),
      ),
    [load],
  )

  useEffect(() => {
    refresh()
    const timer = setInterval(refresh, interval)
    return () => clearInterval(timer)
  }, [refresh, interval])

  return { data, error, refresh }
}
