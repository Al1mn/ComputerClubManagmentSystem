import { useEffect, useState } from 'react'
import { Navigate, Route, Routes, useLocation, useNavigate, useSearchParams } from 'react-router'
import { CircleCheck, X } from 'lucide-react'
import { post } from '../api/client'
import { useClub } from '../hooks/useClub'
import { countdown } from '../utils/club'
import Header from '../components/Header'
import Floor from '../components/Floor'
import Games from '../components/Games'
import Wallet from '../components/Wallet'
import History from '../components/History'
import UsersPage from './UsersPage'
import ChatPage from './ChatPage'
import Rates from '../components/Rates'
import ComputerDialog from '../components/ComputerDialog'
import BookingDialog from '../components/BookingDialog'

export default function DashboardPage({ user }) {
  const { admin } = user
  const navigate = useNavigate()
  const location = useLocation()
  const [query, setQuery] = useSearchParams()
  const page = Math.max(0, Math.min(100000, parseInt(query.get('page'), 10) || 0))
  const { floor, dashboard: data, now, error, reload } = useClub(page)
  const [dialog, setDialog] = useState(null)
  const [pending, setPending] = useState(false)
  const [problem, setProblem] = useState('')
  const [notice, setNotice] = useState('')
  const pc = floor?.stations.find((s) => s.id === dialog?.id)
  const active = !admin && data?.games.find((g) => g.active)
  useEffect(() => {
    setDialog(null)
    setProblem('')
    if (location.pathname.startsWith('/chat')) setNotice('')
    window.scrollTo(0, 0)
  }, [location.key])
  useEffect(() => {
    if (!notice) return
    const timer = setTimeout(() => setNotice(''), 4000)
    return () => clearTimeout(timer)
  }, [notice])
  function openDialog(next) {
    setProblem('')
    setNotice('')
    setDialog(next)
  }
  async function submit(path, input, message) {
    if (pending) return
    setPending(true)
    setProblem('')
    setNotice('')
    try {
      await post(path, input)
      setDialog(null)
      setNotice(message)
      reload()
      if (path === '/bookings') navigate('/bookings')
    } catch (err) {
      setProblem(err.message)
    } finally {
      setPending(false)
    }
  }
  async function logout() {
    try {
      await post('/logout')
      window.location.replace('/login?logout')
    } catch (err) {
      setProblem(err.message)
    }
  }
  const actions = { submit, pending }
  const modal = { ...actions, pc, error: problem, onClose: () => openDialog(null) }
  return (
    <>
      <Header
        user={user}
        logout={logout}
        data={data}
        current={active && active.pc + ' · ' + countdown(active.deadline - now)}
      />
      <main className="wrap">
        {error && (
          <p className="notice error" role="alert">
            {error} Повторяем подключение…
          </p>
        )}
        {problem && !dialog && (
          <p className="notice error" role="alert">
            {problem}
          </p>
        )}
        {notice && (
          <div className="toast" role="status">
            <CircleCheck size={20} />
            {notice}
            <button aria-label="Скрыть уведомление" onClick={() => setNotice('')}>
              <X size={16} />
            </button>
          </div>
        )}
        {data && floor ? (
          <>
            <Routes>
              <Route
                path="/"
                element={
                  <Floor
                    offline={!!error}
                    stations={floor.stations}
                    admin={admin}
                    now={now}
                    onSelect={(id) => openDialog({ type: 'booking', id })}
                    add={() => openDialog({ type: 'computer' })}
                  />
                }
              />
              <Route
                path="/bookings"
                element={<Games games={data.games} admin={admin} now={now} {...actions} />}
              />
              <Route path="/wallet" element={<Wallet data={data} admin={admin} {...actions} />} />
              <Route
                path="/history"
                element={
                  <History
                    data={data}
                    admin={admin}
                    page={page}
                    setPage={(p) => setQuery(p ? { page: p } : {})}
                  />
                }
              />
              {admin && <Route path="/rates" element={<Rates zones={data.zones} {...actions} />} />}
              {admin && <Route path="/users" element={<UsersPage notify={setNotice} />} />}
              <Route
                path={admin ? '/chat/:id?' : '/chat'}
                element={<ChatPage admin={admin} onRead={reload} />}
              />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
            {dialog?.type === 'booking' && pc && (
              <BookingDialog
                {...modal}
                now={now}
                admin={admin}
                available={data.balance && data.balance.total - data.balance.reserved}
                edit={() => openDialog({ type: 'computer', id: pc.id })}
              />
            )}
            {admin && dialog?.type === 'computer' && (
              <ComputerDialog {...modal} zones={data.zones} />
            )}
          </>
        ) : (
          !error && <p role="status">Загрузка…</p>
        )}
      </main>
    </>
  )
}
