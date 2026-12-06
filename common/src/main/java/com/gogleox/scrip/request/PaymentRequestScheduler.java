package com.gogleox.scrip.request;

import com.gogleox.scrip.ledger.AccountLedger;
import java.util.Objects;
import java.util.concurrent.*;

/** Bounded server lifecycle expiry trigger; the ledger writer performs durable transitions. */
public final class PaymentRequestScheduler implements AutoCloseable {
    private final AccountLedger ledger;private final ScheduledExecutorService executor;
    public PaymentRequestScheduler(AccountLedger ledger){this.ledger=Objects.requireNonNull(ledger);executor=Executors.newSingleThreadScheduledExecutor(task->{Thread thread=new Thread(task,"scrip-request-expiry");thread.setDaemon(true);return thread;});}
    public void start(){executor.scheduleWithFixedDelay(()->ledger.expirePaymentRequests(),60,60,TimeUnit.SECONDS);}
    @Override public void close(){executor.shutdownNow();}
}
