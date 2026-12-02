package com.gogleox.scrip.storage;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Bounded server-lifecycle backup scheduler. It only queues work on the ledger writer and never performs
 * filesystem work on a game tick. Configuration is supplied by the server bootstrap and is immutable here.
 */
public final class BackupScheduler implements AutoCloseable {
    private final ScheduledExecutorService scheduler;
    private final JournalFileLedgerStore store;
    private final BackupConfiguration configuration;

    public BackupScheduler(JournalFileLedgerStore store, BackupConfiguration configuration) {
        this.store = Objects.requireNonNull(store, "store");
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "scrip-backup-scheduler");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void start() {
        if (!configuration.enabled()) return;
        long delay = Duration.ofHours(configuration.intervalHours()).toMillis();
        scheduler.scheduleWithFixedDelay(() -> store.backup(store.backupRoot(), configuration.retentionCount()), delay, delay, TimeUnit.MILLISECONDS);
    }

    public BackupConfiguration configuration() { return configuration; }

    @Override public void close() { scheduler.shutdownNow(); }
}
