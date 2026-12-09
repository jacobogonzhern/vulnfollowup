package com.vulnfollowup.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ExecutorService de las importaciones en segundo plano (A13).
 *
 * Es un pool con un número fijo de hilos (app.import.threads, por defecto 2). POST /api/imports guarda el job y
 * responde enseguida; un hilo del pool procesa el fichero. Si llegan más ficheros que hilos, esperan en cola.
 * Spring llama a shutdown() al parar la aplicación.
 */
@Configuration
public class ImportExecutorConfig {

    public static final String IMPORT_EXECUTOR = "importExecutor";

    @Bean(name = IMPORT_EXECUTOR, destroyMethod = "shutdown")
    public ExecutorService importExecutor(@Value("${app.import.threads:2}") int threads) {
        return Executors.newFixedThreadPool(Math.max(1, threads));
    }
}
