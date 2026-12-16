import { useState } from 'react'
import { post } from '../api/client'
import { useClub } from '../hooks/useClub'
import Header from '../components/Header'
import Floor from '../components/Floor'
import Games from '../components/Games'
import Wallet from '../components/Wallet'
import History from '../components/History'
import Rates from '../components/Rates'
import ComputerDialog from '../components/ComputerDialog'
import BookingDialog from '../components/BookingDialog'

export default function DashboardPage({ user }) {
  const { admin } = user
  const [page, setPage] = useState(0)
  const { floor, dashboard: data, now, error, reload } = useClub(page)
  const [dialog, setDialog] = useState(null)
  const [pending, setPending] = useState(false)
  const [problem, setProblem] = useState('')
  const [notice, setNotice] = useState('')
  const pc = floor?.stations.find((station) => station.id === dialog?.id)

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
    } catch (err) {
      setProblem(err.message)
    } finally {
      setPending(false)
    }
  }

  async function logout() {
    try {
      await post('/logout')
      location.replace('/login?logout')
    } catch (err) {
      setProblem(err.message)
    }
  }

  const actions = { submit, pending }
  const modal = { ...actions, pc, error: problem, onClose: () => openDialog(null) }
  return (
    <>
      <Header user={user} logout={logout} />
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
          <p className="notice ok" role="status">
            {notice}
          </p>
        )}
        {data && floor ? (
          <>
            <div className="heading" id="hall">
              <div>
                <small>{admin ? 'УПРАВЛЕНИЕ КЛУБОМ' : 'ЛИЧНЫЙ КАБИНЕТ'}</small>
                <h1>Игровой зал</h1>
              </div>
              {admin ? (
                <button id="add-pc" onClick={() => openDialog({ type: 'computer' })}>
                  ＋ Добавить ПК
                </button>
              ) : (
                <a className="wallet-link" href="#money">
                  <small>Доступно</small>
                  <strong>{data.balance.total - data.balance.reserved} ₸</strong>
                  <b>＋</b>
                </a>
              )}
            </div>
            <div className="layout">
              <Floor
                stations={floor.stations}
                now={now}
                admin={admin}
                onSelect={(id) => openDialog({ type: 'booking', id })}
              />
              <aside>
                <Games games={data.games} admin={admin} now={now} {...actions} />
                <Wallet data={data} admin={admin} {...actions} />
              </aside>
            </div>
            <History data={data} admin={admin} page={page} setPage={setPage} />
            {admin && <Rates zones={data.zones} {...actions} />}
            {dialog?.type === 'booking' && pc && (
              <BookingDialog
                {...modal}
                now={now}
                admin={admin}
                edit={() => openDialog({ type: 'computer', id: pc.id })}
              />
            )}
            {admin && dialog?.type === 'computer' && (
              <ComputerDialog {...modal} zones={data.zones} />
            )}
          </>
        ) : (
          !error && <p role="status">Загрузка карты…</p>
        )}
      </main>
    </>
  )
}
