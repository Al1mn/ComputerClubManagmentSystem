import { useState } from 'react'
import { Link } from 'react-router'
import { Search, UserPlus, Trash2, MessageCircle, ShieldCheck } from 'lucide-react'
import Modal from '../components/Modal'
import { deleteUser, post } from '../api/client'
import { usePolling } from '../hooks/usePolling'

export default function UsersPage({ notify }) {
  const { data, error, refresh } = usePolling('/admin/users', 15000)
  const [query, setQuery] = useState('')
  const [dialog, setDialog] = useState(null)
  const [pending, setPending] = useState(false)
  const [problem, setProblem] = useState('')
  const term = query.trim().toLowerCase()
  const results = data?.filter((u) =>
    [u.name, u.email].some((value) => value.toLowerCase().includes(term)),
  )
  const removing = !!dialog?.id

  function open(user) {
    if (pending) return
    setProblem('')
    setDialog(user)
  }

  async function submit(event) {
    event.preventDefault()
    if (pending) return
    setPending(true)
    setProblem('')
    try {
      if (removing) await deleteUser(dialog.id)
      else {
        const fields = Object.fromEntries(new FormData(event.currentTarget))
        if (new TextEncoder().encode(fields.password).length > 72)
          throw new Error('Пароль должен занимать не более 72 байт.')
        await post('/admin/users', fields)
        setQuery('')
      }
      setDialog(null)
      refresh()
      notify(removing ? 'Игрок удалён.' : 'Аккаунт игрока создан.')
    } catch (err) {
      setProblem(err.message)
    } finally {
      setPending(false)
    }
  }

  return (
    <section className="panel directory">
      <div className="row directory-title">
        <h2>Пользователи</h2>
        <button onClick={() => open({})}>
          <UserPlus size={18} />
          Добавить игрока
        </button>
      </div>
      <label className="entry">
        <Search />
        <input
          type="search"
          aria-label="Поиск пользователей"
          placeholder="Поиск по имени или почте"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
      </label>
      {error && (
        <p role="alert" className="error">
          {error}
        </p>
      )}
      {!data && !error && <p role="status">Загрузка…</p>}
      {results?.length === 0 && <p className="empty">По вашему запросу никто не найден.</p>}
      {results?.map((u) => (
        <article className="person" key={u.id}>
          <span className="avatar" aria-hidden="true">
            {u.admin ? <ShieldCheck size={21} /> : u.name[0]}
          </span>
          <div>
            <strong>{u.name}</strong>
            <small>{u.email}</small>
          </div>
          {u.admin ? (
            <small className="tag">Администратор</small>
          ) : (
            <div className="person-controls">
              <Link to={'/chat/' + u.id} aria-label={'Написать ' + u.name} title="Написать">
                <MessageCircle size={19} />
                <span>Написать</span>
              </Link>
              <button
                className="ghost"
                onClick={() => open(u)}
                aria-label={'Удалить ' + u.name}
                title="Удалить игрока"
              >
                <Trash2 size={18} />
              </button>
            </div>
          )}
        </article>
      ))}
      {dialog && (
        <Modal
          id="manage-user"
          title={removing ? 'Удалить игрока?' : 'Новый игрок'}
          error={problem}
          onClose={() => open(null)}
        >
          <form className="stack" onSubmit={submit}>
            {removing ? (
              <>
                <p>
                  <strong>{dialog.name}</strong>
                  <br />
                  {dialog.email}
                </p>
                <p className="muted">
                  Игрок потеряет доступ, переписка будет удалена. История игр и платежей сохранится
                  без имени и почты. Отменить удаление нельзя.
                </p>
                <div className="row">
                  <button
                    type="button"
                    className="ghost"
                    onClick={() => open(null)}
                    disabled={pending}
                  >
                    Отмена
                  </button>
                  <button className="danger" disabled={pending}>
                    Удалить
                  </button>
                </div>
              </>
            ) : (
              <>
                <label>
                  Имя
                  <input name="name" autoComplete="off" required maxLength={60} pattern=".*\S.*" />
                </label>
                <label>
                  Электронная почта
                  <input name="email" type="email" autoComplete="off" required maxLength={254} />
                </label>
                <label>
                  Пароль
                  <input
                    name="password"
                    type="password"
                    required
                    minLength={8}
                    maxLength={72}
                    autoComplete="new-password"
                    placeholder="От 8 символов"
                  />
                </label>
                <button disabled={pending}>Создать аккаунт</button>
              </>
            )}
          </form>
        </Modal>
      )}
    </section>
  )
}
