package com.bully.process.client;

import com.bully.process.config.ProcessConfig;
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
    private final RestTemplate restTemplate;
    private final ProcessConfig processConfig;

    public PeerClient(ProcessConfig processConfig) {
        this.processConfig = processConfig;
        org.springframework.http.client.SimpleClientHttpRequestFactory factory = 
            new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(250); // 250ms de timeout de conexion
        factory.setReadTimeout(250);    // 250ms de timeout de lectura
        this.restTemplate = new RestTemplate(factory);
    }

    /**
     * Envia un mensaje ELECTION a un proceso par.
     *
     * @param peerUrl  URL base del proceso destino
     * @param senderId ID del proceso que envia la eleccion
     * @param receiverId ID del proceso destino
     * @return true si el peer respondio correctamente, false en caso contrario
     */
    public boolean sendElection(String peerUrl, int senderId, int receiverId) {
        reportEvent("P" + senderId, "ELECTION", "P" + receiverId);
        return send(peerUrl, "/api/process/receive-election", new ElectionMessage("ELECTION", senderId, receiverId));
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
        reportEvent("P" + senderId, "OK", "P" + receiverId);
        return send(peerUrl, "/api/process/receive-ok", new ElectionMessage("OK", senderId, receiverId));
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
        reportEvent("P" + coordinatorId, "COORDINATOR", "P" + receiverId);
        return send(peerUrl, "/api/process/receive-coordinator",
                new ElectionMessage("COORDINATOR", coordinatorId, receiverId));
    }

    /**
     * Obtiene el voto de un peer de forma síncrona.
     */
    public String getVoteFromPeer(String peerUrl, int fromId) {
        try {
            @SuppressWarnings("unchecked")
            java.util.Map<String, String> response = restTemplate.getForObject(
                    peerUrl + "/api/process/vote?fromId=" + fromId,
                    java.util.Map.class
            );
            if (response != null && response.containsKey("vote")) {
                String vote = response.get("vote");
                int peerId = parseIdFromUrl(peerUrl);
                reportEvent("P" + fromId, "SOLICITAR_VOTO", "P" + peerId);
                reportEvent("P" + peerId, "RESPONDER_VOTO:" + vote, "P" + fromId);
                return vote;
            }
        } catch (Exception e) {
            log.warn("No se pudo obtener el voto de {}: {}", peerUrl, e.getMessage());
        }
        return "INACTIVO";
    }

    private int parseIdFromUrl(String url) {
        try {
            String cleanUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
            int lastColon = cleanUrl.lastIndexOf(':');
            if (lastColon != -1) {
                String portStr = cleanUrl.substring(lastColon + 1);
                return Integer.parseInt(portStr) - 8080;
            }
        } catch (Exception ignored) {}
        return 0;
    }

    private boolean send(String peerUrl, String path, ElectionMessage message) {
        try {
            restTemplate.postForEntity(peerUrl + path, message, Void.class);
            return true;
        } catch (Exception e) {
            log.warn("No se pudo enviar mensaje a {}{}: {}", peerUrl, path, e.getMessage());
            return false;
        }
    }

    /**
     * Reporta un evento de red de forma asíncrona al Gateway para su visualización en el frontend.
     */
    private void reportEvent(String remitente, String tipo, String destinatario) {
        String gatewayUrl = processConfig.getGatewayUrl();
        if (gatewayUrl == null || gatewayUrl.isEmpty()) {
            return;
        }
        new Thread(() -> {
            try {
                java.util.Map<String, String> body = java.util.Map.of(
                        "remitente", remitente,
                        "tipo", tipo,
                        "destinatario", destinatario
                );
                restTemplate.postForEntity(gatewayUrl + "/api/procesos/evento", body, Void.class);
            } catch (Exception e) {
                log.debug("No se pudo reportar evento al gateway: {}", e.getMessage());
            }
        }).start();
    }
}
