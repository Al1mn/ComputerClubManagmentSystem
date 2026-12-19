import { NavLink, Link } from 'react-router'
import {
  Monitor,
  CalendarDays,
  History,
  WalletCards,
  LogOut,
  SlidersHorizontal,
  Plus,
  Banknote,
  Clock3,
  Users,
  MessagesSquare,
} from 'lucide-react'

export default function Header({ user, logout, data, current }) {
  const { admin } = user
  const items = [
    ['/', Monitor, 'Зал'],
    ['/bookings', CalendarDays, 'Брони', data?.games.length],
    [
      '/wallet',
      admin ? Banknote : WalletCards,
      admin ? 'Касса' : 'Кошелёк',
      admin ? data?.payments.length : 0,
    ],
    ['/history', History, 'История'],
  ]
  if (admin) items.push(['/rates', SlidersHorizontal, 'Тарифы'], ['/users', Users, 'Игроки'])
  items.push(['/chat', MessagesSquare, 'Чат', data?.unread])
  return (
    <header>
      <div className="bar">
        <Link className="brand" to="/">
          <img src="/logo.svg" alt="" />
          CyberCore
        </Link>
        <nav className={admin ? 'staff-nav' : undefined} aria-label="Разделы">
          {items.map(([path, Icon, name, count]) => (
            <NavLink key={path} to={path} end={path !== '/chat'}>
              <Icon size={19} aria-hidden="true" />
              {name}
              {count > 0 && <b>{count}</b>}
            </NavLink>
          ))}
        </nav>
        {current && (
          <Link to="/bookings" className="playing">
            <Clock3 size={17} />
            {current}
          </Link>
        )}
        {!admin && data && (
          <Link to="/wallet" className="wallet-link" aria-label="Кошелёк">
            <WalletCards size={18} />
            {data.balance.total - data.balance.reserved} ₸ <Plus size={18} />
          </Link>
        )}
        <div className="account">
          <span>{user.name[0]}</span>
          <div>
            {user.name}
            <small>{admin ? 'Администратор' : 'Игрок'}</small>
          </div>
        </div>
        <button className="logout" onClick={logout} aria-label="Выйти" title="Выйти">
          <LogOut size={19} />
        </button>
      </div>
    </header>
  )
}
