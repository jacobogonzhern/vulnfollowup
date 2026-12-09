package com.vulnfollowup.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ExecutorService de las importaciones en segundo plano (A13).
 *
 * Un pool FIJO de hilos (app.import.threads, por defecto 2): POST /api/imports guarda el job y responde 202 al
 * momento; el hilo del pool valida y guarda el fichero. Si llegan más ficheros que hilos esperan en la cola del
 * pool, así que el servidor no se llena de hilos. Spring llama a shutdown() al parar la aplicación
 * (destroyMethod), de modo que las importaciones en curso terminan antes de cerrar.
 */
@Configuration
public class ImportExecutorConfig {

    public static final String IMPORT_EXECUTOR = "importExecutor";

    @Bean(name = IMPORT_EXECUTOR, destroyMethod = "shutdown")
    @Qualifier(IMPORT_EXECUTOR)
    ExecutorService importExecutor(@Value("${app.import.threads:2}") int threads) {
        AtomicInteger counter = new AtomicInteger();
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "import-" + counter.incrementAndGet());
            thread.setDaemon(false);
            return thread;
        };
        return Executors.newFixedThreadPool(Math.max(1, threads), factory);
    }
}
