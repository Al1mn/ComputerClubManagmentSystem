const formatter = (options) =>
  new Intl.DateTimeFormat('ru-RU', {
    timeZone: 'Asia/Almaty',
    hour: '2-digit',
    minute: '2-digit',
    ...options,
  })
export const time = formatter({})
export const date = formatter({ day: '2-digit', month: '2-digit' })

export function countdown(ms) {
  const seconds = Math.max(0, Math.ceil(ms / 1000))
  return [Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60]
    .map((n) => String(n).padStart(2, '0'))
    .join(':')
}

export function stationStatus(pc, now) {
  if (pc.maintenance) return 'offline'
  const slot = pc.slots.find((s) => s.start <= now && s.end > now)
  return !slot ? 'free' : slot.active ? 'active' : 'booked'
}

export function conflicts(slots, start, minutes) {
  return slots.some((s) => s.start < start + minutes * 60000 && s.end > start)
}

export const quote = (rate, minutes) => Math.ceil((rate * minutes) / 60)
