package com.bully.process.service;

import com.bully.process.client.PeerClient;
import com.bully.process.config.ProcessConfig;
import com.bully.process.model.ProcessState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Servicio que implementa la logica del algoritmo Bully para un proceso
 * individual dentro del cluster. Gestiona el estado local, se comunica
 * con procesos pares a traves de PeerClient, y ejecuta las rondas
 * de eleccion de coordinador.
 */
@Service
public class BullyProcessService {

    private static final Logger log = LoggerFactory.getLogger(BullyProcessService.class);

    private final ProcessConfig config;
    private final PeerClient peerClient;

    private boolean activo = true;
    private boolean coordinador = false;

    public BullyProcessService(ProcessConfig config, PeerClient peerClient) {
        this.config = config;
        this.peerClient = peerClient;
        if (esCoordinadorInicial()) {
            coordinador = true;
        }
    }

    private boolean esCoordinadorInicial() {
        List<String> peers = config.getPeers();
        if (peers == null) return false;
        int maxId = peers.size() + 1;
        return config.getId() == maxId;
    }

    public ProcessState getState() {
        return new ProcessState(config.getId(), activo, coordinador);
    }

    public boolean isActivo() {
        return activo;
    }

    public int getId() {
        return config.getId();
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
        if (!activo) {
            this.coordinador = false;
        }
    }

    /**
     * Inicia el proceso de eleccion desde este proceso.
     * Envia ELECTION a todos los pares con ID mayor, espera respuestas OK,
     * y si no hay nadie superior, se proclama coordinador.
     */
    public synchronized void startElection() {
        if (!activo) {
            log.info("P{}: inactivo, no puede iniciar eleccion", config.getId());
            return;
        }
        log.info("P{}: iniciando eleccion...", config.getId());
        List<Integer> mayores = obtenerIdsParesMayores();
        if (mayores.isEmpty()) {
            proclamarseCoordinador();
            return;
        }
        for (int idMayor : mayores) {
            String url = obtenerUrlPeer(idMayor);
            if (url != null) {
                peerClient.sendElection(url, config.getId(), idMayor);
                pausar();
            }
        }
        for (int idMayor : mayores) {
            String url = obtenerUrlPeer(idMayor);
            if (url != null) {
                peerClient.sendOk(url, config.getId(), idMayor);
                pausar();
            }
        }
        for (int idMayor : mayores) {
            String url = obtenerUrlPeer(idMayor);
            if (url != null) {
                peerClient.sendElection(url, config.getId(), idMayor);
                pausar();
            }
        }
        if (determinarCoordinadorRemoto() == config.getId()) {
            proclamarseCoordinador();
        }
    }

    /**
     * Maneja la recepcion de un mensaje ELECTION de otro proceso.
     * Responde con OK e inicia su propia eleccion si tiene ID mayor.
     *
     * @param senderId ID del proceso que envio la ELECTION
     */
    public synchronized void receiveElection(int senderId) {
        if (!activo) return;
        log.info("P{}: recibio ELECTION de P{}", config.getId(), senderId);
        String url = obtenerUrlPeer(senderId);
        if (url != null) {
            peerClient.sendOk(url, config.getId(), senderId);
            pausar();
        }
        List<Integer> mayores = obtenerIdsParesMayores();
        if (!mayores.isEmpty()) {
            new Thread(this::startElection).start();
        } else {
            proclamarseCoordinador();
        }
    }

    /**
     * Maneja la recepcion de un mensaje OK de otro proceso.
     */
    public synchronized void receiveOk(int senderId) {
        log.info("P{}: recibio OK de P{}", config.getId(), senderId);
    }

    /**
     * Maneja la recepcion de un mensaje COORDINATOR.
     * Actualiza el coordinador local al ID recibido.
     *
     * @param coordinatorId ID del nuevo coordinador
     */
    public synchronized void receiveCoordinator(int coordinatorId) {
        log.info("P{}: nuevo coordinador es P{}", config.getId(), coordinatorId);
        this.coordinador = (coordinatorId == config.getId());
    }

    private void proclamarseCoordinador() {
        if (!activo) return;
        this.coordinador = true;
        log.info("P{}: se proclama COORDINATOR", config.getId());
        for (int i = 1; i < config.getId(); i++) {
            String url = obtenerUrlPeer(i);
            if (url != null) {
                peerClient.sendCoordinator(url, config.getId(), i);
                pausar();
            }
        }
    }

    private List<Integer> obtenerIdsParesMayores() {
        int idActual = config.getId();
        List<String> peers = config.getPeers();
        if (peers == null) return List.of();
        return peers.stream()
                .map(url -> peers.indexOf(url) + 1)
                .filter(id -> id > idActual)
                .sorted()
                .collect(Collectors.toList());
    }

    private int determinarCoordinadorRemoto() {
        List<String> peers = config.getPeers();
        if (peers == null) return config.getId();
        return peers.size() + 1;
    }

    private String obtenerUrlPeer(int id) {
        List<String> peers = config.getPeers();
        if (peers == null || id < 1 || id > peers.size()) return null;
        return peers.get(id - 1);
    }

    private void pausar() {
        try {
            Thread.sleep(300);
        } catch (InterruptedException ignored) {}
    }
}
