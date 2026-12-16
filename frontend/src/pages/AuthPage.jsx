import { Mail, LockKeyhole, UserRound, ArrowRight } from 'lucide-react'
import { useState } from 'react'
import { post } from '../api/client'

export default function AuthPage() {
  const signup = location.pathname === '/register'
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  async function submit(event) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    setPending(true)
    try {
      if (signup) {
        if (new TextEncoder().encode(fields.get('password')).length > 72)
          throw new Error('Пароль должен занимать не более 72 байт.')
        await post('/register', Object.fromEntries(fields))
        location.replace('/login?registered')
      } else {
        await post('/login', new URLSearchParams(fields))
        location.replace('/')
      }
    } catch (err) {
      setPending(false)
      setError(err.message)
    }
  }

  return (
    <div className="auth">
      <div className="auth-art" aria-hidden="true">
        <div className="brand">
          <img src="/logo.svg" alt="" />
          CyberCore
        </div>
        <div className="art-caption">Игровой клуб</div>
      </div>
      <main>
        <div className="brand">
          <img src="/logo.svg" alt="" />
          CyberCore
        </div>
        <h1>{signup ? 'Регистрация' : 'Вход в клуб'}</h1>
        <p className="muted">
          {signup ? 'Создайте аккаунт для бронирования ПК.' : 'Войдите, чтобы выбрать компьютер.'}
        </p>
        {error && (
          <p role="alert" className="error">
            {error}
          </p>
        )}
        {!error && location.search === '?registered' && (
          <p className="ok">Аккаунт создан. Войдите в клуб.</p>
        )}
        <form onSubmit={submit}>
          {signup && (
            <label>
              Имя
              <span className="entry">
                <UserRound />
                <input
                  placeholder="Ваше имя"
                  name="name"
                  autoComplete="name"
                  maxLength={60}
                  required
                />
              </span>
            </label>
          )}
          <label>
            Электронная почта
            <span className="entry">
              <Mail />
              <input
                placeholder="player@example.com"
                type="email"
                name={signup ? 'email' : 'username'}
                maxLength={254}
                autoComplete="username"
                required
              />
            </span>
          </label>
          <label>
            Пароль
            <span className="entry">
              <LockKeyhole />
              <input
                placeholder={signup ? 'От 8 символов' : 'Введите пароль'}
                type="password"
                name="password"
                minLength={8}
                maxLength={72}
                autoComplete={signup ? 'new-password' : 'current-password'}
                required
              />
            </span>
          </label>
          <button disabled={pending}>
            {signup ? 'Создать аккаунт' : 'Войти'}
            <ArrowRight size={18} />
          </button>
        </form>
        {signup ? (
          <a href="/login">Уже есть аккаунт? Войти</a>
        ) : (
          <div className="muted">
            Впервые здесь? <a href="/register">Создать аккаунт</a>
          </div>
        )}
      </main>
    </div>
  )
}
