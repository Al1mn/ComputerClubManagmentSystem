import { test } from 'node:test'
import assert from 'node:assert/strict'
import { mergePage } from '../src/utils/chat.js'

function page(ids, more = false) {
  return { messages: ids.map((id) => ({ id })), more }
}

test('paging back keeps old messages when the latest page is refreshed', () => {
  const history = mergePage(page([3, 5], true), page([1, 2]), true)
  const next = page([5, 7], true)
  next.messages[0].seen = true
  const combined = mergePage(history, next)
  assert.deepEqual(
    combined.messages.map((m) => m.id),
    [1, 2, 3, 5, 7],
  )
  assert.equal(combined.messages[3].seen, true)
  assert.equal(combined.more, false)
})

test('after a long absence the newest page still lets the reader load the gap', () => {
  const next = page([20, 22], true)
  assert.deepEqual(mergePage(page([1, 3]), next), next)
})

test('history belongs to one customer even if the browser session changes', () => {
  const first = { ...page([1]), customer: { id: 40 } }
  const next = { ...page([2]), customer: { id: 41 } }
  assert.deepEqual(mergePage(first, next), next)
  assert.equal(mergePage(next, { ...page([1]), customer: next.customer }, true).customer.id, 41)
})
