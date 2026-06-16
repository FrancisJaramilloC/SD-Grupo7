package com.bully.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuracion para el modo de operacion con cluster real.
 * Define las URLs de los procesos remotos cuando la aplicacion
 * opera en modo distribuido en lugar de simulacion local.
 */
@Configuration
@ConfigurationProperties(prefix = "cluster")
public class ClusterProperties {

    private List<String> processUrls;
    private boolean enabled = false;

    public List<String> getProcessUrls() {
        return processUrls;
    }

    public void setProcessUrls(List<String> processUrls) {
        this.processUrls = processUrls;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
