package com.bully.process.service;

import com.bully.process.client.PeerClient;
import com.bully.process.config.ProcessConfig;
import com.bully.process.model.ProcessState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Servicio que implementa la lógica del algoritmo Bully para un proceso
 * individual dentro del cluster. Gestiona el estado local de manera concurrente
 * y no bloqueante, se comunica con procesos pares a través de PeerClient,
 * y ejecuta las rondas de elección de coordinador.
 */
@Service
public class BullyProcessService {

    private static final Logger log = LoggerFactory.getLogger(BullyProcessService.class);

    private final ProcessConfig config;
    private final PeerClient peerClient;

    private final AtomicBoolean activo = new AtomicBoolean(true);
    private final AtomicBoolean coordinador = new AtomicBoolean(false);
    private final AtomicBoolean okRecibido = new AtomicBoolean(false);
    private final AtomicBoolean electionInProgress = new AtomicBoolean(false);
    private final AtomicBoolean bizantino = new AtomicBoolean(false);

    private String votoHonesto = "SI";
    private final Map<Integer, String> votosRecibidos = new ConcurrentHashMap<>();
    private String decisionLocal = "NINGUNA";

    private final Map<Integer, String> peerIdToUrl = new ConcurrentHashMap<>();

    public BullyProcessService(ProcessConfig config, PeerClient peerClient) {
        this.config = config;
        this.peerClient = peerClient;

        // Parsear y registrar dinámicamente las URLs de los peers a sus IDs
        if (config.getPeers() != null) {
            for (String url : config.getPeers()) {
                try {
                    int peerId = parsePeerIdFromUrl(url);
                    peerIdToUrl.put(peerId, url);
                    log.info("P{}: Peer registrado -> ID: {}, URL: {}", config.getId(), peerId, url);
                } catch (Exception e) {
                    log.error("P{}: Error al registrar peer URL '{}': {}", config.getId(), url, e.getMessage());
                }
            }
        }

        if (esCoordinadorInicial()) {
            coordinador.set(true);
        }
    }

    private int parsePeerIdFromUrl(String url) {
        try {
            String cleanUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
            int lastColon = cleanUrl.lastIndexOf(':');
            if (lastColon != -1) {
                String portStr = cleanUrl.substring(lastColon + 1);
                int port = Integer.parseInt(portStr);
                return port - 8080;
            }
        } catch (Exception ignored) {}

        // Fallback: buscar número del host (e.g. process3 -> 3)
        Pattern p = Pattern.compile("process(\\d+)");
        Matcher m = p.matcher(url);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }

        throw new IllegalArgumentException("No se pudo determinar el ID de peer desde URL: " + url);
    }

    private boolean esCoordinadorInicial() {
        int maxId = config.getId();
        for (int peerId : peerIdToUrl.keySet()) {
            if (peerId > maxId) {
                maxId = peerId;
            }
        }
        return config.getId() == maxId;
    }

    public ProcessState getState() {
        return new ProcessState(config.getId(), activo.get(), coordinador.get(), bizantino.get());
    }

    public boolean isActivo() {
        return activo.get();
    }

    public int getId() {
        return config.getId();
    }

    public void setActivo(boolean status) {
        boolean previous = this.activo.getAndSet(status);
        if (!status) {
            this.coordinador.set(false);
        } else if (!previous && status) {
            log.info("P{}: Nodo reactivado, iniciando proceso de eleccion Bully...", config.getId());
            new Thread(this::startElection).start();
        }
    }

    /**
     * Inicia el proceso de elección desde este proceso de forma asíncrona y no bloqueante.
     * Envía ELECTION a todos los pares con ID mayor y espera respuestas OK.
     * Si no recibe ningún OK, se proclama coordinador.
     */
    public void startElection() {
        if (!activo.get()) {
            log.info("P{}: inactivo, no puede iniciar elección", config.getId());
            return;
        }

        // Evitar elecciones concurrentes en el mismo nodo
        if (!electionInProgress.compareAndSet(false, true)) {
            log.info("P{}: Ya hay una elección en curso localmente", config.getId());
            return;
        }

        new Thread(() -> {
            try {
                log.info("P{}: Iniciando ronda de elección...", config.getId());
                okRecibido.set(false);

                List<Integer> mayores = obtenerIdsParesMayores();
                if (mayores.isEmpty()) {
                    proclamarseCoordinador();
                    return;
                }

                // Enviar ELECTION a todos los procesos mayores
                for (int idMayor : mayores) {
                    String url = obtenerUrlPeer(idMayor);
                    if (url != null) {
                        new Thread(() -> {
                            peerClient.sendElection(url, config.getId(), idMayor);
                        }).start();
                    }
                }

                // Esperar a que los procesos superiores respondan con OK
                try {
                    Thread.sleep(config.getTimeoutMs());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                // Si al despertar seguimos activos y nadie nos ha enviado un OK, asumimos el liderazgo
                if (activo.get() && !okRecibido.get()) {
                    proclamarseCoordinador();
                } else {
                    log.info("P{}: Ronda de elección finalizada. Un nodo superior ha tomado el control.", config.getId());
                }
            } finally {
                electionInProgress.set(false);
            }
        }).start();
    }

    /**
     * Maneja la recepción de un mensaje ELECTION de otro proceso.
     * Responde con OK e inicia su propia elección de forma asíncrona.
     *
     * @param senderId ID del proceso que envió la ELECTION
     */
    public void receiveElection(int senderId) {
        if (!activo.get()) return;
        log.info("P{}: Recibió ELECTION de P{}", config.getId(), senderId);

        String url = obtenerUrlPeer(senderId);
        if (url != null) {
            new Thread(() -> {
                peerClient.sendOk(url, config.getId(), senderId);
            }).start();
        }

        // Ejecutar nuestra propia elección para buscar un coordinador de mayor jerarquía
        startElection();
    }

    /**
     * Maneja la recepción de un mensaje OK de otro proceso.
     */
    public void receiveOk(int senderId) {
        if (!activo.get()) return;
        log.info("P{}: Recibió OK de P{}", config.getId(), senderId);
        okRecibido.set(true);
    }

    /**
     * Maneja la recepción de un mensaje COORDINATOR.
     * Actualiza el rol local según el ID del coordinador recibido.
     *
     * @param coordinatorId ID del nuevo coordinador
     */
    public void receiveCoordinator(int coordinatorId) {
        if (!activo.get()) return;
        log.info("P{}: Nuevo coordinador es P{}", config.getId(), coordinatorId);
        this.coordinador.set(coordinatorId == config.getId());
    }

    private void proclamarseCoordinador() {
        if (!activo.get()) return;
        this.coordinador.set(true);
        log.info("P{}: ¡Me proclamo COORDINATOR del cluster!", config.getId());

        // Notificar a todos los procesos con menor ID
        for (Map.Entry<Integer, String> entry : peerIdToUrl.entrySet()) {
            int peerId = entry.getKey();
            if (peerId < config.getId()) {
                String url = entry.getValue();
                new Thread(() -> {
                    peerClient.sendCoordinator(url, config.getId(), peerId);
                }).start();
            }
        }

        // Reportar evento global COORDINATOR -> ALL al Gateway para la consola web
        String gatewayUrl = config.getGatewayUrl();
        if (gatewayUrl != null && !gatewayUrl.isEmpty()) {
            new Thread(() -> {
                try {
                    Map<String, String> body = Map.of(
                            "remitente", "P" + config.getId(),
                            "tipo", "COORDINATOR",
                            "destinatario", "ALL"
                    );
                    new RestTemplate().postForEntity(gatewayUrl + "/api/procesos/evento", body, Void.class);
                } catch (Exception ignored) {}
            }).start();
        }
    }

    private List<Integer> obtenerIdsParesMayores() {
        int idActual = config.getId();
        return peerIdToUrl.keySet().stream()
                .filter(id -> id > idActual)
                .sorted()
                .collect(Collectors.toList());
    }

    private String obtenerUrlPeer(int id) {
        return peerIdToUrl.get(id);
    }

    public boolean isBizantino() {
        return bizantino.get();
    }

    public void setBizantino(boolean value) {
        this.bizantino.set(value);
    }

    public String getVoteFor(int requesterId) {
        if (!activo.get()) {
            return "INACTIVO";
        }
        if (bizantino.get()) {
            // Traición bizantina: envía SI a los impares, NO a los pares
            return (requesterId % 2 == 1) ? "SI" : "NO";
        }
        return votoHonesto;
    }

    public void ejecutarRondaConsenso(String votoHonestoInput) {
        if (!activo.get()) {
            decisionLocal = "INACTIVO";
            return;
        }
        this.votoHonesto = votoHonestoInput;
        this.votosRecibidos.clear();
        this.decisionLocal = "NINGUNA";

        // Registrar nuestro propio voto
        votosRecibidos.put(config.getId(), getVoteFor(config.getId()));

        // Solicitar el voto de todos los demás peers registrados
        for (Map.Entry<Integer, String> entry : peerIdToUrl.entrySet()) {
            int peerId = entry.getKey();
            String url = entry.getValue();
            String peerVote = peerClient.getVoteFromPeer(url, config.getId());
            if (peerVote != null && !"INACTIVO".equals(peerVote)) {
                votosRecibidos.put(peerId, peerVote);
            }
        }

        // Calcular la decisión basada en la mayoría simple
        long siCount = votosRecibidos.values().stream().filter("SI"::equals).count();
        long noCount = votosRecibidos.values().stream().filter("NO"::equals).count();

        if (siCount > noCount) {
            decisionLocal = "SI";
        } else {
            decisionLocal = "NO";
        }
        log.info("P{}: Consenso finalizado. Decisión local: {}. Votos: {}", config.getId(), decisionLocal, votosRecibidos);
    }

    public Map<String, Object> getConsensusResults() {
        return Map.of(
                "id", config.getId(),
                "bizantino", bizantino.get(),
                "decisionLocal", decisionLocal,
                "votosRecibidos", votosRecibidos
        );
    }
}
