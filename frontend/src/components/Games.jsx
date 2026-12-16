import { Link } from 'react-router'
import { CalendarDays } from 'lucide-react'
import { countdown } from '../utils/club'

export default function Games({ games, admin, now, submit, pending }) {
  function change(id, action) {
    submit('/bookings/' + id + '/' + action, undefined, 'Состояние брони обновлено.')
  }
  return (
    <section className="panel" id="games">
      <h2>{admin ? 'Сессии и брони' : 'Мои брони'}</h2>
      {!games.length && (
        <div className="empty">
          <CalendarDays />
          <p>Нет активных игр и броней</p>
          <Link to="/">Выбрать компьютер →</Link>
        </div>
      )}
      {games.map((g) => (
        <article key={g.id}>
          <div className="row">
            <strong>{g.pc}</strong>
            <span className="tag">{g.state}</span>
          </div>
          {admin && <div>{g.customer}</div>}
          <div className="muted">{g.time}</div>
          <div className="row">
            <span>Резерв {g.amount} ₸</span>
            {g.active && <strong className="timer">{countdown(g.deadline - now)}</strong>}
          </div>
          <div className="actions">
            {g.active ? (
              <button value="FINISH" disabled={pending} onClick={() => change(g.id, 'FINISH')}>
                Завершить
              </button>
            ) : (
              <>
                {g.canStart && (
                  <button value="START" disabled={pending} onClick={() => change(g.id, 'START')}>
                    Начать
                  </button>
                )}
                <button
                  className="ghost"
                  value="CANCEL"
                  disabled={pending}
                  onClick={() => change(g.id, 'CANCEL')}
                >
                  Отменить
                </button>
              </>
            )}
          </div>
        </article>
      ))}
      <small>Время Алматы · На старт брони даётся 10 минут.</small>
    </section>
  )
}
