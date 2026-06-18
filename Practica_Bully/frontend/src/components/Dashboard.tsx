import { useState, useEffect, useCallback } from 'react'
import type { Proceso, MensajeRed, EstadoRed } from '../types'
import {
  obtenerEstadoRed,
  desactivarProceso,
  activarProceso,
  iniciarEleccion,
  conectarWebSocket,
  toggleByzantineProceso,
  iniciarConsenso
} from '../services/bullyService'
import NetworkTopology from './NetworkTopology'
import ConsoleLog from './ConsoleLog'
import MetricsPanel from './MetricsPanel'

export default function Dashboard() {
  const [procesos, setProcesos] = useState<Proceso[]>([])
  const [totalMensajes, setTotalMensajes] = useState(0)
  const [mensajes, setMensajes] = useState<MensajeRed[]>([])
  const [simulando, setSimulando] = useState(false)

  // Estados del Consenso Bizantino
  const [votosMatrix, setVotosMatrix] = useState<Record<number, Record<number, string>> | null>(null)
  const [decisiones, setDecisiones] = useState<Record<number, string> | null>(null)
  const [consensoAlcanzado, setConsensoAlcanzado] = useState<boolean | null>(null)
  const [votoHonesto, setVotoHonesto] = useState<string>('SI')
  const [simulandoConsenso, setSimulandoConsenso] = useState(false)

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
    
    // Polling periódico cada 2 segundos para reflejar caídas de procesos reales
    const pollInterval = setInterval(() => {
      sincronizarEstado()
    }, 2000)

    const ws = conectarWebSocket((msg: MensajeRed) => {
      setMensajes((prev) => [...prev, msg])
      if (msg.tipo === 'STATE_UPDATE') {
        sincronizarEstado()
      }
    })
    return () => {
      clearInterval(pollInterval)
      ws.close()
    }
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

  const handleToggleByzantine = async (id: number) => {
    await toggleByzantineProceso(id)
    await sincronizarEstado()
  }

  const handleIniciarConsenso = async () => {
    setSimulandoConsenso(true)
    setMensajes([])
    try {
      const resultado = await iniciarConsenso(votoHonesto)
      setVotosMatrix(resultado.votosMatrix)
      setDecisiones(resultado.decisiones)
      setConsensoAlcanzado(resultado.consensoAlcanzado)
    } catch (e) {
      console.error('Error al iniciar consenso', e)
    } finally {
      setTimeout(() => setSimulandoConsenso(false), 4000)
    }
  }

  const procesoSuperior = procesos.length > 0
    ? procesos.reduce((max, p) => p.id > max.id ? p : max)
    : null
  const mostrarDesactivar = procesoSuperior?.activo
  const activos = procesos.filter(p => p.activo).length

  // Métricas matemáticas para tolerancia a fallos bizantinos
  const N = procesos.filter(p => p.activo).length
  const f = procesos.filter(p => p.activo && p.bizantino).length
  const limiteTolerancia = Math.max(0, Math.floor((N - 1) / 3))
  const formulaCumplida = N >= 3 * f + 1

  return (
    <div className="dashboard">
      <header className="dashboard-header">
        <h1>Algoritmo Bully &amp; Consenso Bizantino</h1>
        <p className="dashboard-subtitle">
          Práctica 2 &middot; {activos}/{procesos.length} procesos activos
        </p>
      </header>

      <div className="dashboard-controls">
        {mostrarDesactivar && procesoSuperior && (
          <button
            className="btn btn-danger"
            onClick={() => handleDesactivar(procesoSuperior.id)}
            disabled={simulando || simulandoConsenso}
          >
            &times; Desactivar P{procesoSuperior.id}
          </button>
        )}
        {!mostrarDesactivar && procesoSuperior && (
          <button
            className="btn btn-success"
            onClick={() => handleActivar(procesoSuperior.id)}
            disabled={simulando || simulandoConsenso}
          >
            + Reactivar P{procesoSuperior.id}
          </button>
        )}
        <button
          className="btn btn-primary"
          onClick={handleIniciarEleccion}
          disabled={simulando || simulandoConsenso || (mostrarDesactivar ?? false)}
        >
          &#9654; Elegir desde P2
        </button>
        <button
          className="btn btn-secondary"
          onClick={sincronizarEstado}
          disabled={simulando || simulandoConsenso}
        >
          &#8635; Refrescar
        </button>
      </div>

      <div className="dashboard-content">
        <NetworkTopology procesos={procesos} />
        <MetricsPanel procesos={procesos} totalMensajes={totalMensajes} />
      </div>

      {/* Panel de Consenso Bizantino */}
      <div className="consensus-container">
        <h2>Consenso Bizantino (Aprobar Transacción)</h2>
        
        <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', alignItems: 'center', marginBottom: '1.2rem' }}>
          <div>
            <label style={{ fontSize: '0.85rem', fontWeight: 600, marginRight: '0.5rem', color: '#6b5d4e' }}>
              Voto Nodos Honestos:
            </label>
            <select 
              value={votoHonesto} 
              onChange={(e) => setVotoHonesto(e.target.value)}
              disabled={simulando || simulandoConsenso}
              style={{ padding: '0.4rem 0.8rem', borderRadius: '8px', border: '1px solid #d5c9b8' }}
            >
              <option value="SI">SI</option>
              <option value="NO">NO</option>
            </select>
          </div>

          <button
            className="btn btn-primary"
            onClick={handleIniciarConsenso}
            disabled={simulando || simulandoConsenso || activos < 2}
          >
            {simulandoConsenso ? 'Consensuando...' : 'Iniciar Consenso'}
          </button>
        </div>

        <div style={{ marginBottom: '1rem' }}>
          <span style={{ fontSize: '0.85rem', fontWeight: 600, color: '#6b5d4e' }}>Configurar comportamiento bizantino:</span>
          <div className="byzantine-toggle-panel">
            {procesos.map(p => (
              <button
                key={p.id}
                onClick={() => handleToggleByzantine(p.id)}
                disabled={!p.activo || simulando || simulandoConsenso}
                className={`byz-toggle-btn ${p.bizantino && p.activo ? 'active' : ''}`}
              >
                {p.bizantino && p.activo ? 'P' + p.id + ' Bizantino' : 'P' + p.id + ' Honesto'}
              </button>
            ))}
          </div>
        </div>

        {votosMatrix && decisiones && (
          <div className="consensus-grid">
            <div>
              <h3 style={{ fontSize: '0.9rem', fontWeight: 600, color: '#6b5d4e', marginBottom: '0.5rem' }}>
                Matriz de Votos Cruzados (Emisor &rarr; Receptor)
              </h3>
              <table className="consensus-table">
                <thead>
                  <tr>
                    <th>De / A</th>
                    {procesos.filter(p => p.activo).map(p => (
                      <th key={p.id}>P{p.id}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {procesos.filter(p => p.activo).map(sender => (
                    <tr key={sender.id}>
                      <td style={{ fontWeight: 'bold' }}>
                        P{sender.id} {sender.bizantino ? '(Bizantino)' : '(Honesto)'}
                      </td>
                      {procesos.filter(p => p.activo).map(receiver => {
                        const vote = votosMatrix[sender.id]?.[receiver.id] || '-'
                        return (
                          <td 
                            key={receiver.id} 
                            className={vote === 'SI' ? 'vote-si' : vote === 'NO' ? 'vote-no' : ''}
                          >
                            <span className={sender.bizantino ? 'vote-byz' : ''}>
                              {vote}
                            </span>
                          </td>
                        )
                      })}
                    </tr>
                  ))}
                  <tr style={{ backgroundColor: '#faf7f0', fontWeight: 'bold' }}>
                    <td>Decisión Final</td>
                    {procesos.filter(p => p.activo).map(receiver => (
                      <td key={receiver.id}>
                        {decisiones[receiver.id] || 'NINGUNA'}
                      </td>
                    ))}
                  </tr>
                </tbody>
              </table>
            </div>

            <div className="consensus-summary">
              <h3 style={{ fontSize: '0.9rem', fontWeight: 600, color: '#6b5d4e', marginBottom: '0.5rem' }}>
                Resultado del Consenso
              </h3>
              
              {consensoAlcanzado ? (
                <div className="consensus-alert alert-success">
                  <strong>Consenso alcanzado:</strong> Todos los nodos honestos acordaron la misma decisión local (<strong>{votoHonesto}</strong>) para aprobar la transacción.
                </div>
              ) : (
                <div className="consensus-alert alert-danger">
                  <strong>Consenso fallido:</strong> Las mentiras de los nodos bizantinos impidieron que la mayoría honesta acordara un valor uniforme.
                </div>
              )}

              <div style={{ backgroundColor: '#FAF7F0', padding: '1rem', borderRadius: '12px', border: '1px solid #e8dfd0', fontSize: '0.85rem' }}>
                <strong style={{ color: '#2d2418', display: 'block', marginBottom: '0.4rem' }}>
                  Análisis Matemático (Tolerancia a Fallos):
                </strong>
                <ul style={{ paddingLeft: '1.2rem', color: '#5c4d3c', lineHeight: 1.5 }}>
                  <li>Nodos activos en la red (<strong>N</strong>): {N}</li>
                  <li>Nodos bizantinos simulados (<strong>f</strong>): {f}</li>
                  <li>Límite de fallos tolerables: <strong>f &le; {(N - 1) / 3 ? ((N - 1) / 3).toFixed(1) : 0}</strong> (máximo {limiteTolerancia} nodo{limiteTolerancia !== 1 ? 's' : ''})</li>
                  <li>
                    Condición <strong>N &ge; 3f + 1</strong>: {' '}
                    <span style={{ fontWeight: 'bold', color: formulaCumplida ? '#4d7242' : '#a04949' }}>
                      {N} &ge; 3({f}) + 1 ({N} &ge; {3 * f + 1}) &rarr; {formulaCumplida ? 'CUMPLIDA' : 'VIOLADA'}
                    </span>
                  </li>
                </ul>
                <p style={{ marginTop: '0.6rem', fontStyle: 'italic', color: '#8f7e6a', fontSize: '0.8rem' }}>
                  {formulaCumplida 
                    ? 'La mayoría honesta tiene la capacidad de anular el ruido malicioso y acordar la decisión unánimemente.'
                    : 'El sistema no puede garantizar el acuerdo seguro. La traición bizantina divide las decisiones de los nodos honestos.'}
                </p>
              </div>
            </div>
          </div>
        )}
      </div>

      <ConsoleLog mensajes={mensajes} />
    </div>
  )
}
