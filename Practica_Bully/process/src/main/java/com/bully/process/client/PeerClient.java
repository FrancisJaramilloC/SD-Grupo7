package com.bully.process.client;

import com.bully.process.dto.ElectionMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Cliente HTTP para comunicarse con los procesos pares en el cluster.
 * Envia mensajes ELECTION, OK y COORDINATOR a otros procesos via REST.
 */
@Component
public class PeerClient {

    private static final Logger log = LoggerFactory.getLogger(PeerClient.class);
    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Envia un mensaje ELECTION a un proceso par.
     *
     * @param peerUrl  URL base del proceso destino
     * @param senderId ID del proceso que envia la eleccion
     * @param receiverId ID del proceso destino
     * @return true si el peer respondio correctamente, false en caso contrario
     */
    public boolean sendElection(String peerUrl, int senderId, int receiverId) {
        return send("/api/process/receive-election", new ElectionMessage("ELECTION", senderId, receiverId));
    }

    /**
     * Envia un mensaje OK como respuesta a una eleccion.
     *
     * @param peerUrl  URL base del proceso destino
     * @param senderId ID del proceso que responde OK
     * @param receiverId ID del proceso que recibira el OK
     * @return true si el peer respondio correctamente, false en caso contrario
     */
    public boolean sendOk(String peerUrl, int senderId, int receiverId) {
        return send("/api/process/receive-ok", new ElectionMessage("OK", senderId, receiverId));
    }

    /**
     * Envia un mensaje COORDINATOR notificando al peer.
     *
     * @param peerUrl        URL base del proceso destino
     * @param coordinatorId  ID del nuevo coordinador
     * @param receiverId     ID del proceso destino
     * @return true si el peer respondio correctamente, false en caso contrario
     */
    public boolean sendCoordinator(String peerUrl, int coordinatorId, int receiverId) {
        return send("/api/process/receive-coordinator",
                new ElectionMessage("COORDINATOR", coordinatorId, receiverId));
    }

    private boolean send(String path, ElectionMessage message) {
        try {
            restTemplate.postForEntity(path, message, Void.class);
            return true;
        } catch (Exception e) {
            log.warn("No se pudo enviar mensaje a {}: {}", path, e.getMessage());
            return false;
        }
    }
}
