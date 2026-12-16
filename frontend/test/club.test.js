import { test } from 'node:test'
import assert from 'node:assert/strict'
import { stationStatus, countdown, conflicts, quote } from '../src/utils/club.js'

const slots = [{ start: 60_000, end: 120_000, active: true }]

test('a station becomes available on the exact end boundary', () => {
  assert.equal(stationStatus({ slots }, 60_000), 'active')
  assert.equal(stationStatus({ slots }, 120_000), 'free')
  assert.equal(stationStatus({ slots: [{ ...slots[0], active: false }] }, 60_000), 'booked')
  assert.equal(stationStatus({ slots, maintenance: true }, 60_000), 'offline')
})

test('adjacent reservations can share an endpoint', () => {
  assert.equal(conflicts(slots, 0, 1), false)
  assert.equal(conflicts(slots, 1, 1), true)
  assert.equal(conflicts(slots, 120_000, 15), false)
})

test('countdown rounds up and cannot be negative', () => {
  assert.equal(countdown(3_600_001), '01:00:01')
  assert.equal(countdown(-10), '00:00:00')
})

test('the quoted hold rounds up to whole tenge', () => {
  assert.equal(quote(601, 15), 151)
  assert.equal(quote(900, 60), 900)
})
