package com.bully.dto;

import com.bully.domain.model.Proceso;
import java.util.List;

/**
 * DTO que representa el estado completo de la red de procesos.
 * Incluye la lista de procesos y las metricas acumuladas de la simulacion.
 */
public class EstadoRed {

    private List<Proceso> procesos;
    private int totalMensajes;
    private Integer coordinadorId;

    public EstadoRed() {}

    public EstadoRed(List<Proceso> procesos, int totalMensajes, Integer coordinadorId) {
        this.procesos = procesos;
        this.totalMensajes = totalMensajes;
        this.coordinadorId = coordinadorId;
    }

    public List<Proceso> getProcesos() {
        return procesos;
    }

    public void setProcesos(List<Proceso> procesos) {
        this.procesos = procesos;
    }

    public int getTotalMensajes() {
        return totalMensajes;
    }

    public void setTotalMensajes(int totalMensajes) {
        this.totalMensajes = totalMensajes;
    }

    public Integer getCoordinadorId() {
        return coordinadorId;
    }

    public void setCoordinadorId(Integer coordinadorId) {
        this.coordinadorId = coordinadorId;
    }
}
