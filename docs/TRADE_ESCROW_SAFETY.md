# Trade escrow safety gate

## P10-T1 result

**Status: BLOCKED.** No player-to-player item or Coin trade service is shipped by P10-T1.

The ledger journal can durably force an escrow intent, but a Minecraft player inventory (including inventory data owned by another mod) is saved through a separate persistence path. The current loader APIs do not provide a common transaction, a durable per-inventory mutation receipt, or a supported forced-save acknowledgement that can be committed atomically with the ledger journal.

Consequently, either apparent ordering has an unresolvable forced-crash window:

1. Remove an item first, then force the ledger escrow record: a crash can preserve neither a recoverable escrow record nor a known durable inventory removal.
2. Force the ledger escrow record first, then remove the item: a crash can leave both the original saved item and a durable escrow claim.

Checking the inventory again on restart does not prove which save reached disk before a power loss, and it cannot safely cover third-party inventory/component ownership. Marker NBT, best-effort player saves, delayed delivery, compensation, and idempotency IDs narrow ordinary failures but do not close this cross-storage durability gap.

## Required evidence before implementation may resume

P10-T1 may proceed only with an executable, loader-parity proof that uses a server-controlled custody store with all of the following properties:

- a durable custody transition that is atomically acknowledged with the financial operation, or a formally recoverable, force-tested protocol that can distinguish pre- and post-mutation player inventory persistence;
- fault injection at custody removal, escrow intent force, Coin settlement, item delivery, return/refund, and each save boundary;
- conservation checks for every item custody unit and Coin amount after each forced stop/restart;
- a full-inventory delivery path that retains a single custody claim without dropping an item into the world;
- coverage for logout, death, dimension changes, backup/restore, cleanup, and compaction; and
- matching Forge and NeoForge dedicated-server evidence.

Until that proof exists, P10-T2 and P11 remain blocked. No GUI, commands, optional payloads, ledger records, or inventory mutations for trade are introduced.
