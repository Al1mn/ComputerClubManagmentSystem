import { Link } from 'react-router'
import { useState } from 'react'
import Modal from './Modal'
import { conflicts, date, quote, stationStatus } from '../utils/club'

export default function BookingDialog({
  pc,
  now,
  admin,
  edit,
  submit,
  pending,
  available,
  ...modal
}) {
  const [later, setLater] = useState(stationStatus(pc, now) !== 'free')
  const [start, setStart] = useState('')
  const [minutes, setMinutes] = useState(60)
  const startTime = later ? Date.parse(start + '+05:00') : now
  const conflict = conflicts(pc.slots, startTime, minutes)

  const lowBalance = !admin && quote(pc.rate, minutes) > available
  function reserve(event) {
    event.preventDefault()
    if (lowBalance || conflict) return
    const fields = new FormData(event.currentTarget)
    submit(
      '/bookings',
      {
        computerId: pc.id,
        minutes,
        start: later ? start : null,
        email: fields.get('email'),
      },
      later ? 'Бронь создана.' : 'Игра началась.',
    )
  }

  return (
    <Modal id="reservation" title={pc.code + ' · ' + pc.zone} {...modal}>
      <p id="spec" className="muted">
        {pc.hardware} · {pc.rate} ₸/ч
      </p>
      {pc.slots.length > 0 && (
        <details open={later}>
          <summary>Занятые интервалы</summary>
          <div>
            {pc.slots.map((slot) => (
              <p key={slot.start}>
                {date.format(slot.start)} – {date.format(slot.end)}
              </p>
            ))}
          </div>
        </details>
      )}
      {!pc.maintenance && (
        <form className="stack" onSubmit={reserve}>
          {admin && (
            <label>
              Почта клиента
              <input type="email" name="email" required />
            </label>
          )}
          <label>
            Начало
            <select
              id="when"
              value={later ? 'later' : 'now'}
              onChange={(e) => setLater(e.target.value === 'later')}
            >
              <option value="now">Сейчас</option>
              <option value="later">Выбрать время</option>
            </select>
          </label>
          {later && (
            <label>
              Дата и время в Алматы
              <input
                type="datetime-local"
                name="start"
                required
                value={start}
                onChange={(e) => setStart(e.target.value)}
              />
            </label>
          )}
          <label>
            Длительность
            <select
              name="minutes"
              value={minutes}
              onChange={(e) => setMinutes(Number(e.target.value))}
            >
              {Array.from({ length: 24 }, (_, i) => (i + 1) * 15).map((m) => (
                <option key={m} value={m}>
                  {m} мин
                </option>
              ))}
            </select>
          </label>
          <div className="row">
            <span>В резерв</span>
            <strong>{quote(pc.rate, minutes)} ₸</strong>
          </div>
          <small>
            Списание за каждую начатую минуту игры. При отмене до старта резерв возвращается.
          </small>
          {lowBalance ? (
            <Link className="fund" to="/wallet">
              Не хватает {quote(pc.rate, minutes) - available} ₸ · Пополнить →
            </Link>
          ) : (
            <button id="submit-booking" disabled={pending || conflict}>
              {conflict ? 'Интервал занят' : later ? 'Забронировать' : 'Начать игру'}
            </button>
          )}
        </form>
      )}
      {admin && (
        <button id="edit-pc" className="ghost" onClick={edit}>
          Настройки ПК
        </button>
      )}
    </Modal>
  )
}
