package com.bully.controller;

import com.bully.config.ClusterProperties;
import com.bully.dto.EstadoRed;
import com.bully.service.BullyElectionService;
import com.bully.service.ClusterElectionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/procesos")
@CrossOrigin(origins = "*")
public class ProcesoController {

    private final BullyElectionService bullyElectionService;
    private final ClusterElectionService clusterElectionService;
    private final ClusterProperties clusterProperties;

    public ProcesoController(BullyElectionService bullyElectionService,
                             ClusterElectionService clusterElectionService,
                             ClusterProperties clusterProperties) {
        this.bullyElectionService = bullyElectionService;
        this.clusterElectionService = clusterElectionService;
        this.clusterProperties = clusterProperties;
    }

    private boolean isModoDistribuido() {
        return clusterProperties.isEnabled();
    }

    /**
     * Obtiene el estado actual de la red de procesos, incluyendo
     * metricas acumuladas (total de mensajes, coordinador actual).
     * En modo distribuido consulta los procesos remotos via HTTP.
     *
     * @return EstadoRed con la lista de procesos y metricas
     */
    @GetMapping
    public ResponseEntity<EstadoRed> obtenerEstadoRed() {
        EstadoRed estado = isModoDistribuido()
                ? clusterElectionService.obtenerEstadoRed()
                : bullyElectionService.obtenerEstadoRed();
        return ResponseEntity.ok(estado);
    }

    /**
     * Desactiva un proceso por su ID. Si el proceso es el coordinador,
     * se marca como inactivo y queda a la espera de una nueva eleccion.
     *
     * @param id Identificador numerico del proceso (1-4)
     * @return Mapa con mensaje de confirmacion
     */
    @PostMapping("/{id}/desactivar")
    public ResponseEntity<Map<String, String>> desactivarProceso(@PathVariable int id) {
        if (isModoDistribuido()) {
            clusterElectionService.desactivarProceso(id);
        } else {
            bullyElectionService.desactivarProceso(id);
        }
        return ResponseEntity.ok(Map.of("mensaje", "Proceso P" + id + " desactivado"));
    }

    /**
     * Activa un proceso previamente desactivado por su ID.
     *
     * @param id Identificador numerico del proceso (1-4)
     * @return Mapa con mensaje de confirmacion
     */
    @PostMapping("/{id}/activar")
    public ResponseEntity<Map<String, String>> activarProceso(@PathVariable int id) {
        if (isModoDistribuido()) {
            clusterElectionService.activarProceso(id);
        } else {
            bullyElectionService.activarProceso(id);
        }
        return ResponseEntity.ok(Map.of("mensaje", "Proceso P" + id + " activado"));
    }

    /**
     * Inicia la simulacion del algoritmo Bully desde un proceso especifico.
     * El proceso detecta la falta de coordinador y comienza la eleccion.
     *
     * @param request Mapa con la clave "procesoInicio" indicando el ID del proceso que inicia
     * @return Mapa con mensaje de confirmacion
     */
    @PostMapping("/iniciar-eleccion")
    public ResponseEntity<Map<String, String>> iniciarEleccion(@RequestBody Map<String, Integer> request) {
        int procesoInicio = request.get("procesoInicio");
        if (isModoDistribuido()) {
            clusterElectionService.iniciarEleccion(procesoInicio);
        } else {
            bullyElectionService.iniciarEleccion(procesoInicio);
        }
        return ResponseEntity.ok(Map.of("mensaje", "Eleccion iniciada desde P" + procesoInicio));
    }

    /**
     * Recibe eventos/mensajes de la red que ocurren en los procesos reales en el cluster
     * y los retransmite al frontend a través de WebSockets.
     */
    @PostMapping("/evento")
    public ResponseEntity<Void> recibirEvento(@RequestBody Map<String, String> request) {
        String remitente = request.get("remitente");
        String tipo = request.get("tipo");
        String destinatario = request.get("destinatario");
        bullyElectionService.enviarMensajeDesdeProceso(remitente, tipo, destinatario);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/toggle-byzantine")
    public ResponseEntity<Void> toggleByzantine(@PathVariable("id") int id) {
        if (isModoDistribuido()) {
            clusterElectionService.toggleByzantine(id);
        } else {
            bullyElectionService.toggleByzantine(id);
        }
        return ResponseEntity.ok().build();
    }

    @PostMapping("/iniciar-consenso")
    public ResponseEntity<Map<String, Object>> iniciarConsenso(@RequestBody Map<String, String> request) {
        String votoHonesto = request.getOrDefault("votoHonesto", "SI");
        Map<String, Object> resultado;
        if (isModoDistribuido()) {
            resultado = clusterElectionService.iniciarConsenso(votoHonesto);
        } else {
            resultado = bullyElectionService.iniciarConsenso(votoHonesto);
        }
        return ResponseEntity.ok(resultado);
    }
}
