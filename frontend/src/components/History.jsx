import { History as HistoryIcon } from 'lucide-react'
export default function History({ data, admin, page, setPage }) {
  return (
    <section id="history" className="panel">
      <h2>История игр</h2>
      {!data.history.length ? (
        <div className="empty">
          <HistoryIcon />
          <p>Здесь появятся завершённые игры и отменённые брони.</p>
        </div>
      ) : (
        <div className="scroll">
          <table>
            <thead>
              <tr>
                <th>ПК</th>
                {admin && <th>Клиент</th>}
                <th>Время</th>
                <th>Статус</th>
                <th>Списано</th>
              </tr>
            </thead>
            <tbody>
              {data.history.map((g) => (
                <tr key={g.id}>
                  <td>{g.pc}</td>
                  {admin && <td>{g.customer}</td>}
                  <td>{g.time}</td>
                  <td>{g.state}</td>
                  <td>{g.amount} ₸</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <div className="actions">
        {page > 0 && (
          <button className="ghost" onClick={() => setPage(page - 1)}>
            ← Новее
          </button>
        )}
        {data.more && (
          <button className="ghost" onClick={() => setPage(page + 1)}>
            Старее →
          </button>
        )}
      </div>
    </section>
  )
}
