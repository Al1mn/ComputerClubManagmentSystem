import Modal from './Modal'

export default function ComputerDialog({ pc, zones, submit, pending, ...modal }) {
  function save(event) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    submit(
      '/admin/computers',
      {
        id: pc?.id,
        code: fields.get('code'),
        hardware: fields.get('hardware'),
        zoneId: Number(fields.get('zoneId')),
        maintenance: fields.has('maintenance'),
      },
      'Компьютер сохранён.',
    )
  }

  return (
    <Modal id="equipment" title="Оборудование" {...modal}>
      <form className="stack" onSubmit={save}>
        <label>
          Номер ПК
          <input
            name="code"
            maxLength={16}
            pattern="[A-Za-z0-9\-]+"
            placeholder="PC-17"
            defaultValue={pc?.code}
            required
          />
        </label>
        <label>
          Зона
          <select name="zoneId" defaultValue={pc?.zoneId}>
            {zones.map((z) => (
              <option key={z.id} value={z.id}>
                {z.name}
              </option>
            ))}
          </select>
        </label>
        <label>
          Комплектация
          <input name="hardware" maxLength={160} defaultValue={pc?.hardware} required />
        </label>
        <label className="check">
          <input type="checkbox" name="maintenance" defaultChecked={pc?.maintenance} />
          На обслуживании
        </label>
        <button disabled={pending}>Сохранить</button>
      </form>
    </Modal>
  )
}
