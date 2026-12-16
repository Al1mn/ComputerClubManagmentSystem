import { useEffect, useRef } from 'react'

export default function Modal({ id, title, onClose, error, children }) {
  const dialog = useRef(null)
  useEffect(() => {
    const node = dialog.current
    node.showModal()
    return () => node.close()
  }, [])
  return (
    <dialog
      id={id}
      aria-labelledby={id + '-title'}
      className="panel"
      ref={dialog}
      onCancel={onClose}
    >
      <div className="row">
        <h2 id={id + '-title'}>{title}</h2>
        <button className="close ghost" aria-label="Закрыть" onClick={onClose}>
          ×
        </button>
      </div>
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
      {children}
    </dialog>
  )
}
