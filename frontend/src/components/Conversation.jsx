import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import { ArrowLeft, Headset, Send, Check, CheckCheck, MessagesSquare } from 'lucide-react'
import { get, post } from '../api/client'
import { usePolling } from '../hooks/usePolling'
import { mergePage } from '../utils/chat'

const format = new Intl.DateTimeFormat('ru-RU', {
  day: 'numeric',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
  timeZone: 'Asia/Almaty',
})

export default function Conversation({ path, admin, onRead, refreshInbox }) {
  const { data, error, refresh } = usePolling(path, 3000)
  const [history, setHistory] = useState(null)
  const [body, setBody] = useState('')
  const [pending, setPending] = useState(false)
  const [loading, setLoading] = useState(false)
  const [problem, setProblem] = useState('')
  const list = useRef(null)
  const stick = useRef(true)
  const anchor = useRef(null)
  const input = useRef(null)
  const lastId = history?.messages.at(-1)?.id

  useEffect(() => {
    if (data) setHistory((old) => mergePage(old, data))
  }, [data])

  useLayoutEffect(() => {
    const box = list.current
    if (!box) return
    if (anchor.current !== null) {
      box.scrollTop = box.scrollHeight - anchor.current
      anchor.current = null
    } else if (stick.current) box.scrollTop = box.scrollHeight
  }, [lastId, history?.messages[0]?.id])

  useEffect(() => {
    if (!data || document.hidden) return
    const incoming = data.messages.findLast((m) => m.admin !== admin && !m.seen)
    if (!incoming) return
    post(path + '/read', { through: incoming.id })
      .then(() => {
        refreshInbox()
        onRead()
      })
      .catch((err) => setProblem(err.message))
  }, [data, admin, path, refreshInbox, onRead])

  async function older() {
    setLoading(true)
    setProblem('')
    try {
      const page = await get(path + '?before=' + history.messages[0].id)
      const box = list.current
      if (!box) return
      anchor.current = box.scrollHeight - box.scrollTop
      setHistory((old) => mergePage(old, page, true))
    } catch (err) {
      setProblem(err.message)
    } finally {
      setLoading(false)
    }
  }

  async function send(e) {
    e.preventDefault()
    if (!body.trim() || pending) return
    setProblem('')
    setPending(true)
    try {
      await post(path, { body: body.trim() })
      stick.current = true
      setBody('')
      refresh()
      refreshInbox()
      input.current?.focus()
    } catch (err) {
      setProblem(err.message)
    } finally {
      setPending(false)
    }
  }

  return (
    <div className="conversation">
      <div className="chat-title">
        {admin && (
          <Link to="/chat" aria-label="Назад к диалогам">
            <ArrowLeft size={20} />
          </Link>
        )}
        <span className="avatar">{admin ? data?.customer.name[0] : <Headset size={21} />}</span>
        <div>
          <h3>{admin ? data?.customer.name || 'Диалог' : 'Администратор'}</h3>
          <small>{admin ? data?.customer.email : 'Поддержка клуба'}</small>
        </div>
      </div>
      <div
        className="messages"
        ref={list}
        role="log"
        aria-label="Переписка"
        onScroll={(e) => {
          const box = e.currentTarget
          stick.current = box.scrollHeight - box.scrollTop - box.clientHeight < 60
        }}
      >
        {!history && !error && <p role="status">Загрузка…</p>}
        {history?.more && (
          <button className="ghost earlier" disabled={loading} onClick={older}>
            Загрузить предыдущие
          </button>
        )}
        {history?.messages.length === 0 && (
          <div className="empty">
            <MessagesSquare />
            {admin
              ? 'Напишите первое сообщение игроку.'
              : 'Есть вопрос о брони или оплате? Напишите администратору.'}
          </div>
        )}
        {history?.messages.map((m) => {
          const mine = m.admin === admin
          return (
            <div key={m.id} className={'bubble ' + (mine ? 'outgoing' : '')}>
              <p>{m.body}</p>
              <small>
                <time dateTime={m.sentAt}>{format.format(new Date(m.sentAt))}</time>
                {mine &&
                  (m.seen ? (
                    <CheckCheck size={16} aria-label="Прочитано" />
                  ) : (
                    <Check size={16} aria-label="Отправлено" />
                  ))}
              </small>
            </div>
          )
        })}
      </div>
      {(error || problem) && (
        <p className="error" role="alert">
          {error || problem}
        </p>
      )}
      <form className="composer" onSubmit={send}>
        <textarea
          ref={input}
          aria-label="Сообщение"
          placeholder="Напишите сообщение…"
          maxLength={2000}
          rows={2}
          value={body}
          readOnly={pending}
          onChange={(e) => setBody(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
              e.preventDefault()
              e.currentTarget.form.requestSubmit()
            }
          }}
        />
        <button disabled={!data || pending || !body.trim()} aria-label="Отправить">
          <Send size={20} />
        </button>
      </form>
    </div>
  )
}
