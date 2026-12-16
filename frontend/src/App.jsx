import { useEffect, useState } from 'react'
import { loadSession } from './api/client'
import AuthPage from './pages/AuthPage'
import DashboardPage from './pages/DashboardPage'

export default function App() {
  const [session, setSession] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => {
    loadSession()
      .then((data) => {
        if (!data.user && !['/login', '/register'].includes(location.pathname)) {
          history.replaceState(null, '', '/login')
        }
        if (data.user && location.pathname !== '/') history.replaceState(null, '', '/')
        setSession(data)
      })
      .catch((err) => setError(err.message))
  }, [])

  if (error)
    return (
      <div className="auth">
        <main className="panel">
          <p role="alert">{error}</p>
          <button onClick={() => location.reload()}>Повторить</button>
        </main>
      </div>
    )
  if (!session)
    return (
      <div className="auth" role="status">
        Подключение к клубу…
      </div>
    )
  return session.user ? <DashboardPage user={session.user} /> : <AuthPage />
}
