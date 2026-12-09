package com.vulnfollowup.service;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test de carrera (A14): muchos hilos actualizan a la vez los contadores compartidos de ImportMetrics y no se
 * puede perder ninguna actualización. Con un {@code int} y {@code ++} este test fallaría casi siempre
 * (el resultado sería menor que el esperado); con AtomicInteger da siempre el número exacto.
 * No necesita Spring ni base de datos.
 */
class ImportMetricsConcurrencyTest {

    private static final int THREADS = 32;
    private static final int JOBS_PER_THREAD = 2_000;

    @Test
    void noSePierdeNingunaActualizacionConMuchosHilosALaVez() throws Exception {
        ImportMetrics metrics = new ImportMetrics();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int t = 0; t < THREADS; t++) {
            final boolean failsAlternately = t % 2 == 0;
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();              // todos los hilos salen a la vez para provocar la carrera
                for (int i = 0; i < JOBS_PER_THREAD; i++) {
                    metrics.jobQueued();
                    if (failsAlternately) {
                        metrics.jobFailed();
                    } else {
                        metrics.jobCompleted(3);
                    }
                }
                return null;
            }));
        }
        assertTrue(ready.await(10, TimeUnit.SECONDS), "los hilos no han arrancado");
        go.countDown();
        for (Future<?> future : futures) {
            future.get(30, TimeUnit.SECONDS); // si un hilo lanzó una excepción, falla aquí
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        int half = THREADS / 2 * JOBS_PER_THREAD;
        ImportMetrics.Snapshot snapshot = metrics.snapshot();
        assertEquals(half, snapshot.failed());
        assertEquals(half, snapshot.completed());
        assertEquals(half * 3, snapshot.importedRecords());
        assertEquals(0, snapshot.inProgress(), "cada importación encolada terminó: no debe quedar ninguna en curso");
    }

    @Test
    void contadoresEmpiezanEnCero() {
        ImportMetrics.Snapshot snapshot = new ImportMetrics().snapshot();
        assertEquals(new ImportMetrics.Snapshot(0, 0, 0, 0), snapshot);
    }
}
