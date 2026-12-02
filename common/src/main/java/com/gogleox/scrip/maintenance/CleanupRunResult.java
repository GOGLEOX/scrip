package com.gogleox.scrip.maintenance;

import java.time.Instant;

/** Durable, bounded cleanup execution result. No balance is ever changed by cleanup. */
public record CleanupRunResult(Instant completedAt, int scannedAccounts, int closedAccounts, int skippedAccounts) {
    public CleanupRunResult {
        if (scannedAccounts < 0 || closedAccounts < 0 || skippedAccounts < 0 || closedAccounts + skippedAccounts != scannedAccounts) throw new IllegalArgumentException("Invalid cleanup result");
    }
}
