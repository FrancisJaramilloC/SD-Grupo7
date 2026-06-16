package com.bully.process.model;

/**
 * Representa el estado actual del proceso Bully.
 */
public class ProcessState {

    private int id;
    private boolean activo;
    private boolean coordinador;

    public ProcessState() {}

    public ProcessState(int id, boolean activo, boolean coordinador) {
        this.id = id;
        this.activo = activo;
        this.coordinador = coordinador;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public boolean isCoordinador() {
        return coordinador;
    }

    public void setCoordinador(boolean coordinador) {
        this.coordinador = coordinador;
    }
}
