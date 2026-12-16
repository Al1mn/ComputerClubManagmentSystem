import { useSearchParams } from 'react-router'
import { ArrowUpRight, Check, Cpu, Plus, MonitorOff } from 'lucide-react'
import { countdown, stationStatus, time } from '../utils/club'

const labels = { free: 'Свободен', active: 'В игре', booked: 'Бронь', offline: 'Сервис' }

function Station({ pc, now, onSelect, admin }) {
  const state = stationStatus(pc, now)
  const next = pc.slots.find((s) => s.end > now)
  let note = ''
  if (state === 'active') note = countdown(next.end - now)
  else if (state === 'booked') note = 'До ' + time.format(next.end)
  else if (next && next.start - now < 86400000) note = 'Бронь ' + time.format(next.start)
  return (
    <button
      className={'pc ' + state}
      onClick={() => onSelect(pc.id)}
      disabled={pc.maintenance && !admin}
      title={pc.hardware}
    >
      <span className="machine" aria-hidden="true">
        <span />
      </span>
      <span className="pc-info">
        <strong>{pc.code}</strong>
        <span className="status">{labels[state]}</span>
        {note && <small>{note}</small>}
      </span>
      <ArrowUpRight size={17} aria-hidden="true" />
    </button>
  )
}

export default function Floor({ stations, now, admin, onSelect, add, offline }) {
  const [query, setQuery] = useSearchParams()
  const zones = [...new Set(stations.map((s) => s.zone))]
  const selected = zones.includes(query.get('zone')) ? query.get('zone') : zones[0]
  const freeOnly = query.get('free') === '1'
  const pcs = stations.filter((pc) => pc.zone === selected)
  const free = pcs.filter((pc) => stationStatus(pc, now) === 'free')
  const visible = freeOnly ? free : pcs
  const hardware = new Set(pcs.map((pc) => pc.hardware))

  function filter(zone, free) {
    setQuery({ zone, ...(free ? { free: '1' } : {}) }, { replace: true })
  }

  return (
    <section id="floor" aria-label="Карта зала">
      <div className="scene">
        <div>
          <span className={offline ? 'online error' : 'online'}>
            {offline ? 'Нет связи' : 'Зал онлайн'}
          </span>
          <h1>Игровой зал</h1>
          <p>
            {admin
              ? 'Выберите ПК для бронирования или настройки'
              : 'Выберите зону и компьютер для игры'}
          </p>
        </div>
        {admin && (
          <button id="add-pc" onClick={add}>
            <Plus size={18} />
            Добавить ПК
          </button>
        )}
      </div>
      {zones.length > 0 && (
        <>
          <div className="toolbar">
            <div className="filters" role="group" aria-label="Зона">
              {zones.map((zone) => (
                <button
                  key={zone}
                  aria-pressed={selected === zone}
                  onClick={() => filter(zone, freeOnly)}
                >
                  {zone}
                </button>
              ))}
            </div>
            <button
              className="toggle"
              role="switch"
              aria-checked={freeOnly}
              onClick={() => filter(selected, !freeOnly)}
            >
              <span>{freeOnly && <Check size={13} />}</span> Только свободные
            </button>
          </div>
          <div className="zone-name">
            <div>
              <h2>{selected}</h2>
              <b>{pcs[0].rate} ₸/час</b>
            </div>
            <span>
              Свободно{' '}
              <strong>
                {free.length} из {pcs.length}
              </strong>
            </span>
          </div>
          {hardware.size === 1 && (
            <p className="hardware">
              <Cpu size={16} />
              {pcs[0].hardware}
            </p>
          )}
          <div className="grid">
            {visible.map((pc) => (
              <Station key={pc.id} pc={pc} now={now} admin={admin} onSelect={onSelect} />
            ))}
          </div>
        </>
      )}
      {!visible.length && (
        <div className="empty">
          <MonitorOff />
          <p>{pcs.length ? 'В этой зоне нет свободных ПК.' : 'В зале пока нет компьютеров.'}</p>
          {freeOnly && (
            <button className="ghost" onClick={() => filter(selected, false)}>
              Показать занятые
            </button>
          )}
        </div>
      )}
    </section>
  )
}
