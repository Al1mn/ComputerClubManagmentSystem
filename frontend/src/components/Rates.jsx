export default function Rates({ zones, submit, pending }) {
  function save(event, id) {
    event.preventDefault()
    const rate = Number(new FormData(event.currentTarget).get('rate'))
    submit('/admin/zones/' + id, { rate }, 'Тариф обновлён для новых броней.')
  }
  return (
    <section className="panel" id="rates">
      <h2>Тарифы по зонам</h2>
      <div className="rates">
        {zones.map((z) => (
          <form key={z.id + '-' + z.hourlyRate} onSubmit={(event) => save(event, z.id)}>
            <label>
              {z.name} · ₸/час
              <input
                type="number"
                name="rate"
                defaultValue={z.hourlyRate}
                min="1"
                max="100000"
                required
              />
            </label>
            <button className="ghost" disabled={pending}>
              Сохранить
            </button>
          </form>
        ))}
      </div>
    </section>
  )
}
