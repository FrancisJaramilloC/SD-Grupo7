package com.bully.service;

import com.bully.config.ClusterProperties;
import com.bully.domain.model.Proceso;
import com.bully.dto.EstadoRed;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Servicio que opera en modo distribuido, comunicandose con procesos
 * remotos reales a traves de HTTP. Se activa cuando cluster.enabled=true.
 */
@Service
public class ClusterElectionService {

    private final ClusterProperties clusterProperties;
    private final ProcessClient processClient;

    public ClusterElectionService(ClusterProperties clusterProperties, ProcessClient processClient) {
        this.clusterProperties = clusterProperties;
        this.processClient = processClient;
    }

    /**
     * Obtiene el estado de la red consultando cada proceso remoto.
     *
     * @return EstadoRed con la informacion agregada del cluster
     */
    public EstadoRed obtenerEstadoRed() {
        List<String> urls = clusterProperties.getProcessUrls();
        List<Proceso> procesos = processClient.obtenerEstados(urls);
        int totalMensajes = 0;
        Integer coordinadorId = null;
        for (Proceso p : procesos) {
            if (p.isCoordinador() && p.isActivo()) {
                coordinadorId = p.getId();
            }
        }
        return new EstadoRed(procesos, totalMensajes, coordinadorId);
    }

    public void desactivarProceso(int id) {
        List<String> urls = clusterProperties.getProcessUrls();
        if (id >= 1 && id <= urls.size()) {
            processClient.desactivar(urls.get(id - 1));
        }
    }

    public void activarProceso(int id) {
        List<String> urls = clusterProperties.getProcessUrls();
        if (id >= 1 && id <= urls.size()) {
            processClient.activar(urls.get(id - 1));
        }
    }

    public void iniciarEleccion(int idInicio) {
        List<String> urls = clusterProperties.getProcessUrls();
        if (idInicio >= 1 && idInicio <= urls.size()) {
            processClient.iniciarEleccion(urls.get(idInicio - 1));
        }
    }
}
