export interface Proceso {
  id: number
  activo: boolean
  coordinador: boolean
  bizantino: boolean
}

export interface MensajeRed {
  remitente: string
  tipo: string
  destinatario: string
  timestamp: string
}

export interface EstadoRed {
  procesos: Proceso[]
  totalMensajes: number
  coordinadorId: number | null
}
