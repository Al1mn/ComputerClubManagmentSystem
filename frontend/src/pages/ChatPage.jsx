import { Link, NavLink, useParams } from 'react-router'
import { MessagesSquare, SquarePen } from 'lucide-react'
import { usePolling } from '../hooks/usePolling'
import Conversation from '../components/Conversation'

export default function ChatPage({ admin, onRead }) {
  const { id } = useParams()
  const { data: threads, error, refresh } = usePolling(admin ? '/admin/chat' : null, 4000)
  const selected = !admin || !!id
  const path = admin ? '/admin/chat/' + id : '/customer/chat'
  return (
    <section
      className={'panel messenger ' + (admin ? 'with-inbox ' : '') + (selected ? 'selected' : '')}
    >
      {admin && (
        <aside className="inbox">
          <div className="row">
            <h2>Диалоги</h2>
            <Link to="/users" aria-label="Написать игроку" title="Написать игроку">
              <SquarePen size={19} />
            </Link>
          </div>
          {error && (
            <p role="alert" className="error">
              {error}
            </p>
          )}
          {!threads && !error && <p role="status">Загрузка…</p>}
          {!threads?.length && threads && (
            <div className="empty">
              Здесь появятся обращения игроков.<Link to="/users">Начать диалог</Link>
            </div>
          )}
          {threads?.map((t) => (
            <NavLink key={t.id} to={'/chat/' + t.id} className="thread">
              <div className="row">
                <strong>{t.name}</strong>
                {t.unread > 0 && <b>{t.unread}</b>}
              </div>
              <small>{t.email}</small>
              <p>
                {t.admin ? 'Клуб · ' : ''}
                {t.snippet}
              </p>
            </NavLink>
          ))}
        </aside>
      )}
      {selected ? (
        <Conversation key={path} path={path} admin={admin} onRead={onRead} refreshInbox={refresh} />
      ) : (
        <div className="empty choose-thread">
          <MessagesSquare />
          Выберите диалог или напишите игроку из списка пользователей.
        </div>
      )}
    </section>
  )
}
