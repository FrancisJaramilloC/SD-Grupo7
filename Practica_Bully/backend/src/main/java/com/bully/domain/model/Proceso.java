package com.bully.domain.model;

/**
 * Representa un proceso dentro del sistema distribuido.
 * Cada proceso tiene un identificador único, un estado de actividad
 * y una bandera que indica si es el coordinador actual.
 */
public class Proceso {

    private int id;
    private boolean activo;
    private boolean coordinador;

    public Proceso() {}

    public Proceso(int id) {
        this.id = id;
        this.activo = true;
        this.coordinador = false;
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
