package com.bully.process;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Aplicacion Spring Boot que representa un proceso individual
 * dentro del cluster del algoritmo Bully.
 * Cada instancia se ejecuta con un ID unico y conoce la URL de sus pares.
 */
@SpringBootApplication
public class ProcessApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProcessApplication.class, args);
    }
}
