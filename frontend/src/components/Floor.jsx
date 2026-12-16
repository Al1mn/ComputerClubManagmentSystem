import { useState } from 'react'
import { countdown, stationStatus, time } from '../utils/club'

const labels = { free: 'Свободен', active: 'В игре', booked: 'Бронь', offline: 'Сервис' }

function Station({ pc, now, onSelect, admin }) {
  const state = stationStatus(pc, now)
  const next = pc.slots.find((s) => s.end > now)
  let note = pc.rate + ' ₸/ч'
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
      <span className="row">
        <strong>{pc.code}</strong>
        <i className="monitor" />
      </span>
      <span className="status">{labels[state]}</span>
      <span className="note">{note}</span>
    </button>
  )
}

export default function Floor({ stations, now, admin, onSelect }) {
  const [filter, setFilter] = useState('Все зоны')
  const zones = [...new Set(stations.map((s) => s.zone))]
  const visible = zones.includes(filter) ? stations.filter((pc) => pc.zone === filter) : stations
  return (
    <section id="floor" aria-label="Карта зала">
      <div className="filters">
        {['Все зоны', ...zones].map((zone) => (
          <button
            key={zone}
            className={zone === filter ? 'selected' : 'ghost'}
            aria-pressed={zone === filter}
            onClick={() => setFilter(zone)}
          >
            {zone}
          </button>
        ))}
      </div>
      <div className="legend">
        {Object.entries(labels).map(([key, name]) => (
          <span key={key} className={'status ' + key}>
            {name} · {visible.filter((p) => stationStatus(p, now) === key).length}
          </span>
        ))}
      </div>
      {zones.map((zone) => {
        const pcs = visible.filter((pc) => pc.zone === zone)
        if (!pcs.length) return null
        return (
          <section className="zone" key={zone}>
            <div className="zone-name">
              <h2>{zone}</h2>
              {pcs[0].rate} ₸/час
            </div>
            <div className="grid">
              {pcs.map((pc) => (
                <Station key={pc.id} pc={pc} now={now} onSelect={onSelect} admin={admin} />
              ))}
            </div>
          </section>
        )
      })}
    </section>
  )
}
