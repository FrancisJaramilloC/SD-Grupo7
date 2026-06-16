import type { Proceso } from '../types'

interface Props {
  procesos: Proceso[]
  totalMensajes: number
}

export default function MetricsPanel({ procesos, totalMensajes }: Props) {
  const activos = procesos.filter((p) => p.activo).length
  const coordinador = procesos.find((p) => p.coordinador && p.activo)

  return (
    <div className="metrics-container">
      <h2>Métricas</h2>
      <div className="metrics-grid">
        <div className="metric-card">
          <div className="metric-value">{totalMensajes}</div>
          <div className="metric-label">Mensajes Totales</div>
        </div>
        <div className="metric-card">
          <div className="metric-value">{activos}/{procesos.length}</div>
          <div className="metric-label">Nodos Activos</div>
        </div>
        <div className="metric-card">
          <div className="metric-value">
            {coordinador ? `P${coordinador.id}` : '---'}
          </div>
          <div className="metric-label">Coordinador</div>
        </div>
      </div>
    </div>
  )
}
