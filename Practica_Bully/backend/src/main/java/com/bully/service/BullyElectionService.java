package com.bully.service;

import com.bully.controller.ElectionWebSocketHandler;
import com.bully.domain.model.Proceso;
import com.bully.dto.EstadoRed;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Servicio que encapsula la logica del algoritmo Bully para eleccion de coordinador
 * en un sistema distribuido simulado. Gestiona el estado de 5 procesos (P1 a P5)
 * y orquesta los mensajes ELECTION, OK y COORDINATOR entre ellos.
 */
@Service
public class BullyElectionService {

    private final List<Proceso> procesos = new CopyOnWriteArrayList<>();
    private final ElectionWebSocketHandler webSocketHandler;
    private int totalMensajes = 0;

    public BullyElectionService(ElectionWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
        inicializarProcesos();
    }

    private void inicializarProcesos() {
        for (int i = 1; i <= 4; i++) {
            procesos.add(new Proceso(i));
        }
        Proceso coordinadorInicial = obtenerProcesoPorId(4);
        coordinadorInicial.setCoordinador(true);
    }

    private Proceso obtenerProcesoPorId(int id) {
        return procesos.stream()
                .filter(p -> p.getId() == id)
                .findFirst()
                .orElse(null);
    }

    private void incrementarContadorMensajes() {
        totalMensajes++;
    }

    private void notificarCambioEstado() {
        webSocketHandler.enviarMensaje("SISTEMA", "STATE_UPDATE", "ALL");
    }

    /**
     * Construye el objeto EstadoRed con la informacion actual de todos los procesos
     * y las metricas acumuladas de la simulacion.
     *
     * @return EstadoRed con procesos y metricas
     */
    public EstadoRed obtenerEstadoRed() {
        Integer coordId = null;
        for (Proceso p : procesos) {
            if (p.isCoordinador() && p.isActivo()) {
                coordId = p.getId();
                break;
            }
        }
        return new EstadoRed(new ArrayList<>(procesos), totalMensajes, coordId);
    }

    /**
     * Desactiva un proceso por su ID. Si es el coordinador, se revoca su rol.
     *
     * @param id Identificador del proceso a desactivar
     */
    public void desactivarProceso(int id) {
        Proceso proceso = obtenerProcesoPorId(id);
        if (proceso != null) {
            proceso.setActivo(false);
            proceso.setCoordinador(false);
            notificarCambioEstado();
        }
    }

    /**
     * Reactiva un proceso previamente desactivado.
     *
     * @param id Identificador del proceso a activar
     */
    public void activarProceso(int id) {
        Proceso proceso = obtenerProcesoPorId(id);
        if (proceso != null) {
            proceso.setActivo(true);
            notificarCambioEstado();
        }
    }

    /**
     * Obtiene una lista ordenada de IDs de procesos activos con ID mayor al dado.
     *
     * @param idMenor ID base para filtrar procesos mayores
     * @return Lista de IDs de procesos activos con ID superior
     */
    private List<Integer> obtenerActivosMayores(int idMenor) {
        return procesos.stream()
                .filter(p -> p.isActivo() && p.getId() > idMenor)
                .map(Proceso::getId)
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * Inicia la eleccion Bully desde un proceso especifico en un hilo separado.
     * El proceso envia ELECTION a todos los procesos con mayor ID,
     * espera respuestas OK, y el de mayor ID activo se proclama coordinador.
     *
     * @param idInicio ID del proceso que detecta la falta de coordinador e inicia la eleccion
     */
    public void iniciarEleccion(int idInicio) {
        new Thread(() -> ejecutarEleccion(idInicio)).start();
    }

    /**
     * Ejecuta el flujo principal de la eleccion Bully desde un proceso.
     * Envia mensajes ELECTION, procesa respuestas OK, ejecuta rondas recursivas
     * y proclama al coordinador final.
     *
     * @param idInicio ID del proceso que inicia la eleccion
     */
    private void ejecutarEleccion(int idInicio) {
        pausarInicial();
        String remitente = "P" + idInicio;
        List<Integer> mayores = obtenerActivosMayores(idInicio);
        if (mayores.isEmpty()) {
            proclamarCoordinador(idInicio);
            notificarCambioEstado();
            return;
        }
        enviarElection(remitente, mayores);
        int ganador = enviarOkYActualizarGanador(remitente, mayores, idInicio);
        ejecutarRecursivas(mayores);
        proclamarSiEsGanador(ganador);
        notificarCambioEstado();
    }

    /**
     * Pausa de 200ms al inicio de la eleccion para simular latencia de red.
     */
    private void pausarInicial() {
        try {
            Thread.sleep(200);
        } catch (InterruptedException ignored) {}
    }

    /**
     * Envia mensajes ELECTION desde un proceso remitente a una lista de destinatarios.
     *
     * @param remitente Nombre del proceso que envia (ej. "P2")
     * @param destinos  Lista de IDs de procesos destinatarios
     */
    private void enviarElection(String remitente, List<Integer> destinos) {
        for (int id : destinos) {
            webSocketHandler.enviarMensaje(remitente, "ELECTION", "P" + id);
            incrementarContadorMensajes();
            pausarSimulacion();
        }
    }

    /**
     * Envia mensajes OK desde una lista de procesos hacia un origen,
     * y retorna el ID mas alto entre ellos (incluyendo el ID inicial).
     *
     * @param origen    Nombre del proceso destinatario de los OK (ej. "P2")
     * @param ids       Lista de IDs de procesos que responden OK
     * @param idInicial ID base para calcular el ganador
     * @return El ID mas alto entre los procesos que respondieron y el ID inicial
     */
    private int enviarOkYActualizarGanador(String origen, List<Integer> ids, int idInicial) {
        int ganador = idInicial;
        for (int id : ids) {
            webSocketHandler.enviarMensaje("P" + id, "OK", origen);
            incrementarContadorMensajes();
            pausarSimulacion();
            ganador = Math.max(ganador, id);
        }
        return ganador;
    }

    /**
     * Envia mensajes OK desde una lista de procesos hacia un origen.
     *
     * @param origen Nombre del proceso destinatario de los OK
     * @param ids    Lista de IDs de procesos que responden OK
     */
    private void enviarOk(String origen, List<Integer> ids) {
        for (int id : ids) {
            webSocketHandler.enviarMensaje("P" + id, "OK", origen);
            incrementarContadorMensajes();
            pausarSimulacion();
        }
    }

    /**
     * Ejecuta la eleccion recursiva para cada ID en la lista.
     *
     * @param ids Lista de IDs de procesos que deben ejecutar su propia eleccion
     */
    private void ejecutarRecursivas(List<Integer> ids) {
        for (int id : ids) {
            ejecutarEleccionRecursiva(id);
        }
    }

    /**
     * Ejecuta una ronda recursiva de la eleccion desde un proceso.
     * Envia ELECTION a procesos superiores, recibe OK y se proclama
     * coordinador si no existen procesos activos con mayor ID.
     *
     * @param idInicio ID del proceso que ejecuta la ronda recursiva
     */
    private void ejecutarEleccionRecursiva(int idInicio) {
        List<Integer> mayores = obtenerActivosMayores(idInicio);
        if (mayores.isEmpty()) {
            return;
        }
        enviarElection("P" + idInicio, mayores);
        enviarOk("P" + idInicio, mayores);
        ejecutarRecursivas(mayores);
        proclamarSiNoHaySuperiores(idInicio);
    }

    /**
     * Proclama al proceso como coordinador si no hay procesos activos con ID superior.
     *
     * @param idInicio ID del proceso a evaluar
     */
    private void proclamarSiNoHaySuperiores(int idInicio) {
        Proceso proceso = obtenerProcesoPorId(idInicio);
        if (proceso != null && proceso.isActivo()) {
            List<Integer> activosMayores = obtenerActivosMayores(idInicio);
            if (activosMayores.isEmpty()) {
                proclamarCoordinador(idInicio);
            }
        }
    }

    /**
     * Determina el ID del proceso activo con mayor ID en el sistema.
     *
     * @return ID del proceso activo mas alto, o -1 si no hay procesos activos
     */
    private int determinarCoordinador() {
        return procesos.stream()
                .filter(Proceso::isActivo)
                .mapToInt(Proceso::getId)
                .max()
                .orElse(-1);
    }

    /**
     * Proclama a un proceso como coordinador y notifica a los demas procesos
     * mediante mensajes COORDINATOR.
     *
     * @param idCoordinador ID del proceso que se proclama coordinador
     */
    private void proclamarCoordinador(int idCoordinador) {
        for (Proceso p : procesos) {
            p.setCoordinador(p.getId() == idCoordinador && p.isActivo());
        }
        Proceso coordinador = obtenerProcesoPorId(idCoordinador);
        if (coordinador != null && coordinador.isActivo()) {
            for (Proceso p : procesos) {
                if (p.isActivo() && p.getId() < idCoordinador) {
                    webSocketHandler.enviarMensaje("P" + idCoordinador, "COORDINATOR", "P" + p.getId());
                    incrementarContadorMensajes();
                    pausarSimulacion();
                }
            }
            webSocketHandler.enviarMensaje("P" + idCoordinador, "COORDINATOR", "ALL");
            incrementarContadorMensajes();
        }
        notificarCambioEstado();
    }

    /**
     * Proclama al proceso ganador si coincide con el coordinador determinado.
     *
     * @param procesoGanador ID del proceso ganador segun la ronda de OK
     */
    private void proclamarSiEsGanador(int procesoGanador) {
        int idCoordinador = determinarCoordinador();
        if (idCoordinador == procesoGanador) {
            proclamarCoordinador(idCoordinador);
        }
    }

    /**
     * Pausa de 500ms entre mensajes para simular latencia de red y
     * permitir la visualizacion en el frontend.
     */
    private void pausarSimulacion() {
        try {
            Thread.sleep(500);
        } catch (InterruptedException ignored) {}
    }

    /**
     * Transmite un mensaje del algoritmo desde un proceso remoto hacia la UI,
     * registra las métricas e induce una actualización de topología si es necesario.
     */
    public void enviarMensajeDesdeProceso(String remitente, String tipo, String destinatario) {
        if (!"STATE_UPDATE".equals(tipo)) {
            incrementarContadorMensajes();
        }
        webSocketHandler.enviarMensaje(remitente, tipo, destinatario);
        if ("COORDINATOR".equals(tipo) || "STATE_UPDATE".equals(tipo)) {
            webSocketHandler.enviarMensaje("SISTEMA", "STATE_UPDATE", "ALL");
        }
    }

    /**
     * Cambia el estado honesto/bizantino de un nodo.
     */
    public void toggleByzantine(int id) {
        Proceso p = obtenerProcesoPorId(id);
        if (p != null) {
            p.setBizantino(!p.isBizantino());
            notificarCambioEstado();
        }
    }

    /**
     * Ejecuta una simulación local del consenso bizantino, calculando la matriz
     * de votos y el acuerdo de los nodos honestos en base al algoritmo.
     */
    public Map<String, Object> iniciarConsenso(String votoHonesto) {
        List<Proceso> activos = procesos.stream()
                .filter(Proceso::isActivo)
                .collect(Collectors.toList());

        Map<Integer, Map<Integer, String>> votosMatrix = new java.util.HashMap<>();
        Map<Integer, String> decisiones = new java.util.HashMap<>();

        // Inicializar la matriz para cada emisor (sender)
        for (Proceso sender : activos) {
            votosMatrix.put(sender.getId(), new java.util.HashMap<>());
        }

        // Llenar la matriz de votos cruzados
        for (Proceso receiver : activos) {
            for (Proceso sender : activos) {
                String vote;
                if (!sender.isBizantino()) {
                    vote = votoHonesto;
                } else {
                    // Bizantino: Envía SI a los impares, NO a los pares
                    vote = (receiver.getId() % 2 == 1) ? "SI" : "NO";
                }
                votosMatrix.get(sender.getId()).put(receiver.getId(), vote);
            }
        }

        // Calcular la decisión local de cada proceso receptor
        for (Proceso receiver : activos) {
            long siCount = 0;
            long noCount = 0;
            for (Proceso sender : activos) {
                String vote = votosMatrix.get(sender.getId()).get(receiver.getId());
                if ("SI".equals(vote)) {
                    siCount++;
                } else if ("NO".equals(vote)) {
                    noCount++;
                }
            }
            String decision = (siCount > noCount) ? "SI" : "NO";
            decisiones.put(receiver.getId(), decision);
        }

        // Evaluar si los nodos honestos lograron llegar a consenso
        List<Proceso> honestosActivos = activos.stream()
                .filter(p -> !p.isBizantino())
                .collect(Collectors.toList());

        int f = activos.size() - honestosActivos.size();
        int N = activos.size();
        boolean lamportCumplida = N >= 3 * f + 1;

        boolean consensoAlcanzado = true;
        if (!honestosActivos.isEmpty()) {
            String primeraDecision = decisiones.get(honestosActivos.get(0).getId());
            for (Proceso honesto : honestosActivos) {
                if (!decisiones.get(honesto.getId()).equals(primeraDecision)) {
                    consensoAlcanzado = false;
                    break;
                }
            }
        }
        // Si la condición de Lamport está violada y hay bizantinos, el consenso no es seguro
        if (!lamportCumplida && f > 0) {
            consensoAlcanzado = false;
        }

        // Simulación visual en segundo plano para animar el intercambio de mensajes en la UI
        new Thread(() -> {
            for (Proceso receiver : activos) {
                for (Proceso sender : activos) {
                    String vote = votosMatrix.get(sender.getId()).get(receiver.getId());
                    webSocketHandler.enviarMensaje("P" + receiver.getId(), "SOLICITAR_VOTO", "P" + sender.getId());
                    incrementarContadorMensajes();
                    try { Thread.sleep(80); } catch (Exception ignored) {}
                    webSocketHandler.enviarMensaje("P" + sender.getId(), "RESPONDER_VOTO:" + vote, "P" + receiver.getId());
                    incrementarContadorMensajes();
                    try { Thread.sleep(80); } catch (Exception ignored) {}
                }
            }
            webSocketHandler.enviarMensaje("SISTEMA", "STATE_UPDATE", "ALL");
        }).start();

        Map<String, Object> resultado = new java.util.HashMap<>();
        resultado.put("votosMatrix", votosMatrix);
        resultado.put("decisiones", decisiones);
        resultado.put("consensoAlcanzado", consensoAlcanzado);
        return resultado;
    }
}
