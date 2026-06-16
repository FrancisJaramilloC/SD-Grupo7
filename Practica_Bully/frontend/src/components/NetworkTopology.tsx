import type { Proceso } from '../types'

interface Props {
  procesos: Proceso[]
}

function getStatusLabel(proceso: Proceso): string {
  if (!proceso.activo) return 'Inactivo'
  if (proceso.coordinador) return 'Coordinador'
  return 'Activo'
}

function getStatusClass(proceso: Proceso): string {
  if (!proceso.activo) return 'node-inactive'
  if (proceso.coordinador) return 'node-coordinator'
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
            {proceso.coordinador && <div className="node-crown">👑</div>}
          </div>
        ))}
      </div>
    </div>
  )
}
