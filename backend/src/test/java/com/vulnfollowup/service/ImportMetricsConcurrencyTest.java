package com.vulnfollowup.service;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImportMetricsConcurrencyTest {

    @Test
    void conVariosHilosNoSePierdenSumas() throws InterruptedException {
        ImportMetrics metrics = new ImportMetrics();
        List<Thread> hilos = new ArrayList<>();

        for (int i = 0; i < 10; i++) {
            Thread hilo = new Thread(new Runnable() {
                @Override
                public void run() {
                    for (int j = 0; j < 1000; j++) {
                        metrics.jobQueued();
                        metrics.jobCompleted(1);
                    }
                }
            });
            hilos.add(hilo);
            hilo.start();
        }
        for (Thread hilo : hilos) {
            hilo.join();
        }

        assertEquals(10000, metrics.snapshot().getCompleted());
        assertEquals(10000, metrics.snapshot().getImportedRecords());
        assertEquals(0, metrics.snapshot().getInProgress());
    }
}
