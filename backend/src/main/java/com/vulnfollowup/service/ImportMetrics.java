package com.vulnfollowup.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

// Contadores de importaciones. AtomicInteger porque los usan varios hilos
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

    public static class Snapshot {

        private final int inProgress;
        private final int completed;
        private final int failed;
        private final int importedRecords;

        public Snapshot(int inProgress, int completed, int failed, int importedRecords) {
            this.inProgress = inProgress;
            this.completed = completed;
            this.failed = failed;
            this.importedRecords = importedRecords;
        }

        public int getInProgress() {
            return inProgress;
        }

        public int getCompleted() {
            return completed;
        }

        public int getFailed() {
            return failed;
        }

        public int getImportedRecords() {
            return importedRecords;
        }
    }
}
