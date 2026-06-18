import type { Proceso } from '../types'

interface Props {
  procesos: Proceso[]
}

function getStatusLabel(proceso: Proceso): string {
  if (!proceso.activo) return 'Inactivo'
  if (proceso.coordinador) return 'Coordinador'
  if (proceso.bizantino) return 'Bizantino'
  return 'Activo'
}

function getStatusClass(proceso: Proceso): string {
  if (!proceso.activo) return 'node-inactive'
  if (proceso.coordinador) return 'node-coordinator'
  if (proceso.bizantino) return 'node-byzantine'
  return 'node-active'
}

export default function NetworkTopology({ procesos }: Props) {
  return (
    <div className="network-container">
      <h2>Topología de Red</h2>
      <div className="network-nodes">
        {procesos.map((proceso) => (
          <div key={proceso.id} className={`network-node ${getStatusClass(proceso)}`}>
            <div className="node-id">P{proceso.id}</div>
            <div className="node-status">{getStatusLabel(proceso)}</div>
            {proceso.coordinador && (
              <div className="node-crown" style={{ top: '-15px' }}>
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="#b08a27" width="22" height="22">
                  <path d="M5 16L3 5l5 4 4-7 4 7 5-4-2 11H5zm14 2c0 .6-.4 1-1 1H6c-.6 0-1-.4-1-1v-1h14v1z"/>
                </svg>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  )
}
