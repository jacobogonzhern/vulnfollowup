package com.vulnfollowup.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Contadores de las importaciones (A14). Es el recurso COMPARTIDO entre los hilos del ExecutorService de la
 * importación (A13): varios ficheros se procesan a la vez y todos actualizan los mismos números.
 *
 * Con un {@code int} normal, {@code contador++} son tres pasos (leer, sumar, escribir) y dos hilos pueden
 * pisarse y perder una suma. {@link AtomicInteger} hace cada operación de forma atómica (instrucción CAS de la
 * CPU) sin bloquear hilos. El test ImportMetricsConcurrencyTest comprueba que no se pierde ninguna.
 */
@Component
public class ImportMetrics {

    /** Importaciones en cola o procesándose ahora mismo. */
    private final AtomicInteger inProgress = new AtomicInteger();
    private final AtomicInteger completed = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();
    /** Vulnerabilidades guardadas en total por todas las importaciones completadas. */
    private final AtomicInteger importedRecords = new AtomicInteger();

    public void jobQueued() {
        inProgress.incrementAndGet();
    }

    public void jobCompleted(int records) {
        importedRecords.addAndGet(records);
        completed.incrementAndGet();
        inProgress.decrementAndGet();
    }

    public void jobFailed() {
        failed.incrementAndGet();
        inProgress.decrementAndGet();
    }

    public Snapshot snapshot() {
        return new Snapshot(inProgress.get(), completed.get(), failed.get(), importedRecords.get());
    }

    /** Copia de los contadores en un momento dado (lo que devuelve GET /api/imports/stats). */
    public record Snapshot(int inProgress, int completed, int failed, int importedRecords) { }
}
