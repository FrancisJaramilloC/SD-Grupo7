import { useEffect, useRef } from 'react'
import type { MensajeRed } from '../types'

interface Props {
  mensajes: MensajeRed[]
}

export default function ConsoleLog({ mensajes }: Props) {
  const endRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [mensajes])

  return (
    <div className="console-container">
      <h2>Consola de Mensajes</h2>
      <div className="console-log">
        {mensajes.length === 0 && (
          <div className="console-empty">Esperando mensajes...</div>
        )}
        {mensajes.map((msg, i) => (
          <div key={i} className="console-line">
            <span className="console-time">[{msg.timestamp}]</span>
            <span className="console-msg">
              {msg.remitente} → <strong>{msg.tipo}</strong> → {msg.destinatario}
            </span>
          </div>
        ))}
        <div ref={endRef} />
      </div>
    </div>
  )
}
