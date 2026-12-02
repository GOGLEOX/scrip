# $crip | Backup and restore runbook

## Status

The storage layer can create and verify a consistent local journal backup with a manifest and SHA-256 digests. Administrators may use `/scrip admin backup create`, `status`, and `verify`; create is queued on the storage writer and completion feedback is returned on the server thread. Do not use an unverified copied world directory as a financial backup.

## Backup contents

Each backup is a self-contained directory containing the committed journal, and, when present, the checkpoint manifest and its referenced snapshot. `backup.manifest` records the creation instant, latest durable sequence, checkpoint sequence, and SHA-256 digest for every copied artifact.

The backup operation is queued behind existing journal writes on the single storage writer. It therefore includes all writes acknowledged before the backup request and none which are acknowledged afterwards. It does not block a Minecraft server tick.

## Schedule and retention

Automatic local backups default to enabled every 24 hours, retaining seven verified backup directories. Server operators may set `scrip.backup.enabled`, `scrip.backup.interval-hours` (1--744), and `scrip.backup.retention-count` (1--365) as JVM properties. Scheduling uses a dedicated daemon thread and queues actual backup work on the storage writer. Retention deletes only directories that independently pass manifest, hash, and recovery verification; unverified directories are left untouched for operator inspection.

## Offline verification and restore procedure

1. Stop the server and retain the original world directory unchanged.
2. Verify the intended backup with `JournalFileLedgerStore.verifyBackup(...)`. A failed result is not restorable.
3. Choose a new, empty restore directory. The restore API refuses an existing nonempty directory and never overwrites a live world.
4. Run `JournalFileLedgerStore.restoreBackup(backupDirectory, emptyTargetDirectory)`.
5. Open the restored ledger and run its normal `verify()` recovery check before starting a server against it.
6. Compare the reported durable sequence to the backup receipt. Do not replace the original world until this check succeeds.

## Failure handling

Corrupt manifests, absent committed journal files, digest mismatches, malformed journal frames, unsupported future schemas, and mid-journal corruption fail closed. A torn final journal tail remains the only repairable case and is quarantined by the existing journal recovery rule. No failure creates an empty ledger or resets balances, claims, organizations, idempotency records, or settlements.

## Current P10 stop condition

Account-ledger recovery now consumes a versioned, GZIP-compressed canonical operation-history checkpoint, so it preserves accounts, organizations, permanent claims, idempotency records, and settlement records through a checkpoint restart. Snapshot payloads have a separate 64 MiB hard bound from individual 1 MiB journal frames and are validated before publication. This representation still grows with the journal, so it is not yet a production-safe replacement for a compact domain-state snapshot. Backup scheduling, backup-retention deletion, and journal segment retirement remain disabled until compact account-state serialization and its migration coverage are proven.
