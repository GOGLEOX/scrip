package com.gogleox.scrip.maintenance;

import com.gogleox.scrip.ledger.AccountLedger;
import java.time.Duration;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** Coarse server-lifecycle cleanup scheduler; execution is queued on the ledger writer, never a game tick. */
public final class CleanupScheduler implements AutoCloseable {
    private final AccountLedger ledger; private final Supplier<? extends Collection<UUID>> online; private final ScheduledExecutorService executor;
    public CleanupScheduler(AccountLedger ledger,Supplier<? extends Collection<UUID>> online){this.ledger=Objects.requireNonNull(ledger);this.online=Objects.requireNonNull(online);executor=Executors.newSingleThreadScheduledExecutor(task->{Thread thread=new Thread(task,"scrip-cleanup-scheduler");thread.setDaemon(true);return thread;});}
    public void start(){long delay=Duration.ofHours(ledger.maintenanceConfiguration().intervalHours()).toMillis();executor.scheduleWithFixedDelay(()->ledger.runMaintenance(online.get()),delay,delay,TimeUnit.MILLISECONDS);}
    @Override public void close(){executor.shutdownNow();}
}
