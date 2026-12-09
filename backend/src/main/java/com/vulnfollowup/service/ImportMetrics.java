package com.vulnfollowup.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Contadores de las importaciones (A14). Los comparten todos los hilos del ExecutorService.
 *
 * Con un int normal, contador++ no es seguro entre hilos: dos hilos pueden leer el mismo valor y una suma se pierde.
 * AtomicInteger hace cada operación de una sola vez, sin que otro hilo se meta en medio, y sin bloquear.
 * El test ImportMetricsConcurrencyTest lo comprueba.
 */
@Component
public class ImportMetrics {

    private final AtomicInteger inProgress = new AtomicInteger();
    private final AtomicInteger completed = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();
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
