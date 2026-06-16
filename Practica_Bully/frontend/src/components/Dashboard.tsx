import { useState, useEffect, useCallback } from 'react'
import type { Proceso, MensajeRed, EstadoRed } from '../types'
import { obtenerEstadoRed, desactivarProceso, activarProceso, iniciarEleccion, conectarWebSocket } from '../services/bullyService'
import NetworkTopology from './NetworkTopology'
import ConsoleLog from './ConsoleLog'
import MetricsPanel from './MetricsPanel'

export default function Dashboard() {
  const [procesos, setProcesos] = useState<Proceso[]>([])
  const [totalMensajes, setTotalMensajes] = useState(0)
  const [mensajes, setMensajes] = useState<MensajeRed[]>([])
  const [simulando, setSimulando] = useState(false)

  const sincronizarEstado = useCallback(async () => {
    try {
      const estado: EstadoRed = await obtenerEstadoRed()
      setProcesos(estado.procesos)
      setTotalMensajes(estado.totalMensajes)
    } catch {
      console.error('Error al obtener estado de la red')
    }
  }, [])

  useEffect(() => {
    sincronizarEstado()
    const ws = conectarWebSocket((msg: MensajeRed) => {
      setMensajes((prev) => [...prev, msg])
      if (msg.tipo === 'STATE_UPDATE') {
        sincronizarEstado()
      }
    })
    return () => ws.close()
  }, [sincronizarEstado])

  const handleDesactivar = async (id: number) => {
    await desactivarProceso(id)
    await sincronizarEstado()
  }

  const handleActivar = async (id: number) => {
    await activarProceso(id)
    await sincronizarEstado()
  }

  const handleIniciarEleccion = async () => {
    setSimulando(true)
    setMensajes([])
    setTotalMensajes(0)
    await iniciarEleccion(2)
    setTimeout(() => setSimulando(false), 10000)
  }

  const procesoSuperior = procesos.find((p) => p.id === 5)
  const mostrarDesactivar = procesoSuperior?.activo
  const activos = procesos.filter(p => p.activo).length

  return (
    <div className="dashboard">
      <header className="dashboard-header">
        <h1>Algoritmo Bully</h1>
        <p className="dashboard-subtitle">
          Simulación de elección de coordinador &middot; {activos}/5 procesos activos
        </p>
      </header>

      <div className="dashboard-controls">
        {mostrarDesactivar && (
          <button
            className="btn btn-danger"
            onClick={() => handleDesactivar(5)}
            disabled={simulando}
          >
            &times; Desactivar P5
          </button>
        )}
        {!mostrarDesactivar && procesoSuperior && (
          <button
            className="btn btn-success"
            onClick={() => handleActivar(5)}
            disabled={simulando}
          >
            + Reactivar P5
          </button>
        )}
        <button
          className="btn btn-primary"
          onClick={handleIniciarEleccion}
          disabled={simulando || mostrarDesactivar}
        >
          &#9654; Elegir desde P2
        </button>
        <button
          className="btn btn-secondary"
          onClick={sincronizarEstado}
          disabled={simulando}
        >
          &#8635; Refrescar
        </button>
      </div>

      <div className="dashboard-content">
        <NetworkTopology procesos={procesos} />
        <MetricsPanel procesos={procesos} totalMensajes={totalMensajes} />
      </div>

      <ConsoleLog mensajes={mensajes} />
    </div>
  )
}
