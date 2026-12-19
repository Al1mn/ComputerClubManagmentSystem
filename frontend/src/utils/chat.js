export function mergePage(history, page, older = false) {
  if (!history || !history.messages.length) return page
  if (history.customer?.id !== page.customer?.id) return page
  // If more than a full page arrived while hidden, page back from the new tail.
  if (!older && page.more && page.messages[0].id > history.messages.at(-1).id) return page
  const messages = new Map(history.messages.map((m) => [m.id, m]))
  for (const m of page.messages) messages.set(m.id, m)
  return {
    ...page,
    messages: [...messages.values()].sort((a, b) => a.id - b.id),
    more: older ? page.more : history.more,
  }
}
