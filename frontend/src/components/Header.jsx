export default function Header({ user, logout }) {
  return (
    <header>
      <div className="wrap bar">
        <a className="brand" href="/">
          <img src="/logo.svg" alt="" />
          CyberCore
        </a>
        <nav>
          <a href="#hall">Зал</a>
          <a href="#games">Брони</a>
          <a href="#money">{user.admin ? 'Касса' : 'Кошелёк'}</a>
          <a href="#history">История</a>
          {user.admin && <a href="#rates">Тарифы</a>}
        </nav>
        <span className="profile">{user.name}</span>
        <button className="ghost" onClick={logout}>
          Выйти
        </button>
      </div>
    </header>
  )
}
