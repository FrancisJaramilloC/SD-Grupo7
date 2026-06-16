package com.bully.dto;

/**
 * DTO que representa un mensaje intercambiado entre procesos en la red.
 * Se transmite via WebSocket al frontend para su visualizacion en la consola.
 */
public class MensajeRed {

    private String remitente;
    private String tipo;
    private String destinatario;
    private String timestamp;

    public MensajeRed() {}

    public MensajeRed(String remitente, String tipo, String destinatario, String timestamp) {
        this.remitente = remitente;
        this.tipo = tipo;
        this.destinatario = destinatario;
        this.timestamp = timestamp;
    }

    public String getRemitente() {
        return remitente;
    }

    public void setRemitente(String remitente) {
        this.remitente = remitente;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getDestinatario() {
        return destinatario;
    }

    public void setDestinatario(String destinatario) {
        this.destinatario = destinatario;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
