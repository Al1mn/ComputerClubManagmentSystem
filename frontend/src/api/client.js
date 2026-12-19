let csrfToken

async function request(path, options = {}) {
  let response
  try {
    response = await fetch('/api' + path, { ...options, credentials: 'same-origin' })
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new Error('Нет связи с сервером клуба.')
  }
  if (response.status === 401) {
    if (path === '/login') throw new Error('Неверная почта или пароль.')
    window.location.replace('/login')
    throw new Error('Сессия истекла.')
  }
  if (response.status === 403 && path !== '/session') {
    // Login, logout and session expiry invalidate the previous CSRF token.
    const session = await loadSession()
    if (!session.user && !['/register', '/login'].includes(path)) window.location.replace('/login')
    throw new Error(
      'Действие недоступно или сессия изменилась. Проверьте вход и повторите попытку.',
    )
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new Error(problem?.message || 'Не удалось выполнить запрос. Попробуйте ещё раз.')
  }
  if (response.headers.get('content-type')?.includes('application/json')) return response.json()
}

export async function loadSession() {
  const session = await request('/session')
  csrfToken = session.csrfToken
  return session
}

export function post(path, data) {
  const headers = { 'X-CSRF-TOKEN': csrfToken }
  const form = data instanceof URLSearchParams
  if (!form && data !== undefined) headers['Content-Type'] = 'application/json'
  return request(path, { method: 'POST', headers, body: form ? data : JSON.stringify(data) })
}

export const getFloor = (signal) => request('/floor', { signal })
export const getDashboard = (page, signal) => request('/dashboard?page=' + page, { signal })

export const get = (path, signal) => request(path, { signal })
export const deleteUser = (id) =>
  request('/admin/users/' + id, { method: 'DELETE', headers: { 'X-CSRF-TOKEN': csrfToken } })
