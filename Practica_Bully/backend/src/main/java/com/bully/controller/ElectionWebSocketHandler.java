package com.bully.controller;

import com.bully.dto.MensajeRed;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Manejador de WebSocket para transmitir mensajes del algoritmo Bully
 * a todos los clientes conectados en tiempo real.
 */
@Component
public class ElectionWebSocketHandler extends TextWebSocketHandler {

    private final Set<WebSocketSession> sesiones = new CopyOnWriteArraySet<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sesiones.add(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sesiones.remove(session);
    }

    /**
     * Envia un mensaje de red a todos los clientes WebSocket conectados.
     *
     * @param remitente    Nombre del proceso que envia el mensaje (ej. "P2")
     * @param tipo         Tipo de mensaje: ELECTION, OK, COORDINATOR
     * @param destinatario Nombre del proceso destinatario (ej. "P3") o "ALL" si es broadcast
     */
    public void enviarMensaje(String remitente, String tipo, String destinatario) {
        String timestamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        MensajeRed mensaje = new MensajeRed(remitente, tipo, destinatario, timestamp);
        String json;
        try {
            json = objectMapper.writeValueAsString(mensaje);
        } catch (IOException e) {
            return;
        }
        TextMessage textMessage = new TextMessage(json);
        for (WebSocketSession sesion : sesiones) {
            if (sesion.isOpen()) {
                try {
                    sesion.sendMessage(textMessage);
                } catch (IOException ignored) {}
            }
        }
    }
}
