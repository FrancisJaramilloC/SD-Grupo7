package com.bully.process.dto;

/**
 * Mensaje intercambiado entre procesos durante la eleccion Bully.
 */
public class ElectionMessage {

    private String type;
    private int senderId;
    private int receiverId;

    public ElectionMessage() {}

    public ElectionMessage(String type, int senderId, int receiverId) {
        this.type = type;
        this.senderId = senderId;
        this.receiverId = receiverId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getSenderId() {
        return senderId;
    }

    public void setSenderId(int senderId) {
        this.senderId = senderId;
    }

    public int getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(int receiverId) {
        this.receiverId = receiverId;
    }
}
