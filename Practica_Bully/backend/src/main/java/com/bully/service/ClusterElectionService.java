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

    public void toggleByzantine(int id) {
        List<String> urls = clusterProperties.getProcessUrls();
        if (id >= 1 && id <= urls.size()) {
            processClient.toggleByzantine(urls.get(id - 1));
        }
    }

    public java.util.Map<String, Object> iniciarConsenso(String votoHonesto) {
        List<String> urls = clusterProperties.getProcessUrls();
        
        // 1. Obtener estados de los nodos para identificar los activos
        List<Proceso> procesos = processClient.obtenerEstados(urls);
        java.util.List<Integer> activosIds = procesos.stream()
                .filter(Proceso::isActivo)
                .map(Proceso::getId)
                .collect(java.util.stream.Collectors.toList());

        // 2. Iniciar consenso en paralelo en cada nodo activo
        activosIds.parallelStream().forEach(id -> {
            try {
                processClient.iniciarConsenso(urls.get(id - 1), votoHonesto);
            } catch (Exception ignored) {}
        });

        // Dar un pequeño margen para que finalicen las llamadas cruzadas HTTP
        try {
            Thread.sleep(600);
        } catch (InterruptedException ignored) {}

        // 3. Recopilar resultados de cada nodo activo
        java.util.Map<Integer, java.util.Map<Integer, String>> votosMatrix = new java.util.HashMap<>();
        java.util.Map<Integer, String> decisiones = new java.util.HashMap<>();

        // Inicializar filas de la matriz por emisor (sender)
        for (Integer senderId : activosIds) {
            votosMatrix.put(senderId, new java.util.HashMap<>());
        }

        for (Integer receiverId : activosIds) {
            try {
                java.util.Map<String, Object> res = processClient.obtenerResultadosConsenso(urls.get(receiverId - 1));
                if (res != null && !res.isEmpty()) {
                    String decision = (String) res.get("decisionLocal");
                    decisiones.put(receiverId, decision);

                    @SuppressWarnings("unchecked")
                    java.util.Map<String, String> votosRecibidos = (java.util.Map<String, String>) res.get("votosRecibidos");
                    if (votosRecibidos != null) {
                        for (java.util.Map.Entry<String, String> entry : votosRecibidos.entrySet()) {
                            int senderId = Integer.parseInt(entry.getKey());
                            String vote = entry.getValue();
                            if (votosMatrix.containsKey(senderId)) {
                                votosMatrix.get(senderId).put(receiverId, vote);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        // 4. Evaluar consenso de la mayoría honesta
        java.util.List<Proceso> honestosActivos = procesos.stream()
                .filter(p -> p.isActivo() && !p.isBizantino())
                .collect(java.util.stream.Collectors.toList());

        int f = activosIds.size() - honestosActivos.size();
        int N = activosIds.size();
        boolean lamportCumplida = N >= 3 * f + 1;

        boolean consensoAlcanzado = true;
        if (!honestosActivos.isEmpty()) {
            String primeraDecision = decisiones.get(honestosActivos.get(0).getId());
            for (Proceso honesto : honestosActivos) {
                String decision = decisiones.get(honesto.getId());
                if (decision == null || !decision.equals(primeraDecision)) {
                    consensoAlcanzado = false;
                    break;
                }
            }
        }
        // Si la condición de Lamport está violada y hay bizantinos, el consenso no es seguro
        if (!lamportCumplida && f > 0) {
            consensoAlcanzado = false;
        }

        java.util.Map<String, Object> resultado = new java.util.HashMap<>();
        resultado.put("votosMatrix", votosMatrix);
        resultado.put("decisiones", decisiones);
        resultado.put("consensoAlcanzado", consensoAlcanzado);
        return resultado;
    }
}
