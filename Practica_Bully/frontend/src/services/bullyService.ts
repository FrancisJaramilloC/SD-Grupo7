import type { EstadoRed, MensajeRed } from '../types'

const API_BASE = 'http://localhost:8080/api'
const WS_URL = 'ws://localhost:8080/ws/election'

export async function obtenerEstadoRed(): Promise<EstadoRed> {
  const res = await fetch(`${API_BASE}/procesos`)
  return res.json()
}

export async function desactivarProceso(id: number): Promise<void> {
  await fetch(`${API_BASE}/procesos/${id}/desactivar`, { method: 'POST' })
}

export async function activarProceso(id: number): Promise<void> {
  await fetch(`${API_BASE}/procesos/${id}/activar`, { method: 'POST' })
}

export async function iniciarEleccion(procesoInicio: number): Promise<void> {
  await fetch(`${API_BASE}/procesos/iniciar-eleccion`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ procesoInicio }),
  })
}

export function conectarWebSocket(
  onMensaje: (msg: MensajeRed) => void,
  onError?: () => void,
): WebSocket {
  const ws = new WebSocket(WS_URL)

  ws.onmessage = (event) => {
    try {
      const mensaje: MensajeRed = JSON.parse(event.data)
      onMensaje(mensaje)
    } catch {
      console.warn('Mensaje WS no válido:', event.data)
    }
  }

  ws.onerror = () => {
    onError?.()
  }

  ws.onclose = () => {
    setTimeout(() => {
      conectarWebSocket(onMensaje, onError)
    }, 3000)
  }

  return ws
}

export async function toggleByzantineProceso(id: number): Promise<void> {
  await fetch(`${API_BASE}/procesos/${id}/toggle-byzantine`, { method: 'POST' })
}

export async function iniciarConsenso(votoHonesto: string): Promise<{
  votosMatrix: Record<number, Record<number, string>>
  decisiones: Record<number, string>
  consensoAlcanzado: boolean
}> {
  const res = await fetch(`${API_BASE}/procesos/iniciar-consenso`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ votoHonesto }),
  })
  return res.json()
}
