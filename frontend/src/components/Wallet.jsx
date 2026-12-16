export default function Wallet({ data, admin, submit, pending }) {
  function request(event) {
    event.preventDefault()
    const amount = Number(new FormData(event.currentTarget).get('amount'))
    submit('/customer/top-ups', { amount }, 'Заявка отправлена. Оплатите её на кассе клуба.')
  }
  function review(id, approve) {
    submit('/admin/top-ups/' + id, { approve }, approve ? 'Деньги зачислены.' : 'Заявка отклонена.')
  }
  return (
    <section className="panel" id="money">
      <h2>{admin ? 'Касса' : 'Кошелёк'}</h2>
      {!admin && (
        <>
          <div className="credit">
            <span>Доступно для игры</span>
            <strong>{data.balance.total - data.balance.reserved} ₸</strong>
          </div>
          <div className="row">
            <span>Баланс</span>
            <strong>{data.balance.total} ₸</strong>
          </div>
          <div className="row muted">
            <span>В резерве</span>
            <span>{data.balance.reserved} ₸</span>
          </div>
          {!data.pending && (
            <form className="stack" onSubmit={request}>
              <label>
                Сумма, ₸
                <input
                  type="number"
                  name="amount"
                  placeholder="1 000"
                  min="1"
                  max="1000000"
                  required
                />
              </label>
              <button disabled={pending}>Пополнить на кассе</button>
            </form>
          )}
          <small>Средства поступят после подтверждения оплаты сотрудником.</small>
        </>
      )}
      {admin && !data.payments.length && <p className="muted">Новых заявок нет.</p>}
      {!admin && data.payments.length > 0 && <h3>Заявки на пополнение</h3>}
      {data.payments.map((p) => (
        <article key={p.id}>
          <div className="row">
            <strong>{p.amount} ₸</strong>
            <span>{p.state}</span>
          </div>
          <small>{p.time}</small>
          {admin && (
            <>
              <div>{p.customer}</div>
              <div className="actions">
                <button value="true" disabled={pending} onClick={() => review(p.id, true)}>
                  Оплачено
                </button>
                <button
                  value="false"
                  disabled={pending}
                  className="ghost"
                  onClick={() => review(p.id, false)}
                >
                  Отклонить
                </button>
              </div>
            </>
          )}
        </article>
      ))}
    </section>
  )
}
