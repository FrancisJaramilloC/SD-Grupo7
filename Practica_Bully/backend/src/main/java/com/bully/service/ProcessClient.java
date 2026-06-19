package com.bully.service;

import com.bully.domain.model.Proceso;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Cliente HTTP para comunicarse con procesos remotos en un cluster real.
 * Se utiliza cuando la aplicacion opera en modo distribuido.
 */
@Component
public class ProcessClient {

    private final RestTemplate restTemplate;

    public ProcessClient() {
        org.springframework.http.client.SimpleClientHttpRequestFactory factory = 
            new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(250); // 250ms de timeout de conexion
        factory.setReadTimeout(250);    // 250ms de timeout de lectura
        this.restTemplate = new RestTemplate(factory);
    }

    /**
     * Obtiene el estado de todos los procesos remotos en el cluster.
     *
     * @param urls Lista de URLs base de los procesos (indice = ID - 1)
     * @return Lista de estados de los procesos
     */
    public List<Proceso> obtenerEstados(List<String> urls) {
        return IntStream.range(0, urls.size())
                .parallel()
                .mapToObj(i -> {
                    try {
                        Proceso p = restTemplate.getForObject(urls.get(i) + "/api/process/state", Proceso.class);
                        if (p != null) return p;
                    } catch (Exception ignored) {}
                    Proceso fallback = new Proceso(i + 1);
                    fallback.setActivo(false);
                    return fallback;
                })
                .sequential()
                .collect(Collectors.toList());
    }

    /**
     * Obtiene el estado de un proceso remoto especifico.
     *
     * @param url URL base del proceso
     * @return Estado del proceso, o un objeto por defecto si falla la conexion
     */
    public Proceso obtenerEstado(String url, int id) {
        try {
            Proceso p = restTemplate.getForObject(url + "/api/process/state", Proceso.class);
            if (p != null) return p;
        } catch (Exception ignored) {}
        Proceso fallback = new Proceso(id);
        fallback.setActivo(false);
        return fallback;
    }

    public void desactivar(String url) {
        try {
            restTemplate.postForEntity(url + "/api/process/deactivate", null, Void.class);
        } catch (Exception ignored) {}
    }

    public void activar(String url) {
        try {
            restTemplate.postForEntity(url + "/api/process/activate", null, Void.class);
        } catch (Exception ignored) {}
    }

    public void iniciarEleccion(String url) {
        try {
            restTemplate.postForEntity(url + "/api/process/start-election", null, Void.class);
        } catch (Exception ignored) {}
    }

    public void toggleByzantine(String url) {
        try {
            restTemplate.postForEntity(url + "/api/process/toggle-byzantine", null, Void.class);
        } catch (Exception ignored) {}
    }

    public void iniciarConsenso(String url, String votoHonesto) {
        try {
            java.util.Map<String, String> body = java.util.Map.of("votoHonesto", votoHonesto);
            restTemplate.postForEntity(url + "/api/process/start-consensus", body, Void.class);
        } catch (Exception ignored) {}
    }

    @SuppressWarnings("unchecked")
    public java.util.Map<String, Object> obtenerResultadosConsenso(String url) {
        try {
            return restTemplate.getForObject(url + "/api/process/consensus-results", java.util.Map.class);
        } catch (Exception ignored) {}
        return java.util.Map.of();
    }
}
