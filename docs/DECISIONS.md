# $crip | Architectural Decisions

## Approved
- Phases 1–4 product baseline in master specification; Minecraft 1.21.1, Java 21, Forge+NeoForge first release; optional client installation and full existing economy functionality unchanged.
- **ADR-0001 ACCEPTED 2026-11-12:** Snapshot + durable append-only journal as v1 backend. Previous Phase 4 SQLite selection is superseded. SQLite is only a possible future optional backend.
- **ADR-0002 CAPABILITY ACCEPTED 2026-11-12:** Adjustable automatic stale-account cleanup and admin cleanup/journal commands; exact safety defaults recommended below.
- Serilum Starter Kit Forge+NeoForge, FTB Quests NeoForge 1.21.1, future GOGLEOX shop provider API, ChunkLock integration objective remain planned, not implemented.
- One-time starter/reward claims must survive cleanup; 100 visible transaction records per account do not set journal or claims retention.
- Private development until all v1 features pass real tests. P00 scaffold now exists; no economy implementation exists.

## Recommended maintenance safety defaults [not independently user-selected]
- Inactive for 365 days, auto check every 24 hours, zero-balance offline `PLAYER` accounts only.
- No automatic deletion of nonzero balances, frozen/held/settlement-related accounts, org accounts or organization-linked personal accounts.
- Forced durable account closure with claim-preserving tombstone; known UUID remains offline-payable. Safe compaction after validated snapshot and verified recovery point.
- Manual `preview/run/status/set` commands, journal `compact/verify` commands, backed-up bounded work, operator audit.

## Recommended architecture [not independent product approvals]
- `LedgerStore` interface with only journal/snapshot implemented for v1; Java NIO I/O, one bounded writer, replay tests, snapshot manifests and backup.
- Serilum command-on-kit recipe and immutable starter-grant identity; FTB Quests command reward on NeoForge; future shop settlement API and refund recovery; all adapters optional.
- P01 journal proof must precede P02 economic state. P03-M introduces maintenance controls, P10-M implements actual automated cleanup and compaction.

## Pending implementation policy decisions
- Fee destination (burn vs treasury), organization dissolution, ownership succession and account limits.
- FTB Quests team vs player reward, repeatable payout identity; Serilum fallback policy.
- Whether a separately retained audit register is needed beyond player-visible 100 history entries and required claims/settlements.

## P09 wallet presentation decisions | 2026-11-27

- Wallet, HUD, theme, local display preferences, and window placement are presentation-only client state. They never create or mutate balances.
- A connected optional client receives a wallet refresh only after a server-side durable commit. Administrative adjustments and lifecycle changes refresh the affected online negotiated client; unmodified clients retain command feedback only.
- Server branding is restricted to a bounded display name and an optional resource-pack texture identifier. Do not add raw file uploads, remote downloads, client-provided branding, or arbitrary asset bytes to the wallet protocol.
- The wallet has a content-safe minimum size rather than compressing payment fields or confirmation controls below readable bounds.
- NeoForge optional payload registration is public and version-aligned with the shared wallet protocol. This is required for the loader to advertise the server-bound handshake payload before the client sends it; package-private registration previously produced a client login disconnect rather than a safe optional-client fallback.

## P10 backup and migration safety | 2026-11-27

- A backup is a self-contained, SHA-256-manifested copy made by the journal writer after all preceding durable writes. Restore is offline-only into an empty target and verifies the copied data before acknowledging success.
- A snapshot newer than the server-supported schema and a migration gap are fail-closed conditions. Future migrations must be explicit adjacent immutable transformations; no best-effort or silent defaulting is allowed.
- Account-ledger checkpoints serialize the canonical durable operation sequence using a versioned GZIP codec and preserve balances, organization funds, claims, idempotency keys, and pending settlements. Checkpoints have a 64 MiB hard bound independent of the 1 MiB journal-frame limit. P10 permits verified backup rotation and retention; journal segment retirement remains independently gated to P10-M rather than inferred from backup success.
- Supported OS/filesystem and filesystem atomic-rename fallback; backup schedule/retention.
- Explicit nonzero-balance forfeiture/sweep requires separate user authorization and is not in v1.

## P10-M maintenance execution | 2026-12-01

- Cleanup runs only through the serialized ledger writer after a verified backup has completed. It closes at most the persisted maintenance batch and never modifies a balance.
- A tombstone retains the personal account UUID, known-player record, claims, settlement identifiers, and operation metadata. Verified login or an incoming payment reactivates the account; starter grants remain protected by their permanent claim.
- Compaction writes a checkpoint, takes a verified backup, and only then rewrites the journal with frames after that checkpoint. It runs outside server ticks and is restricted to the existing administrator command path.

## P10-R1 payment requests | 2026-12-05

- A payment request is a durable invitation, never a debit, hold, reservation, or authority for automatic collection. Only a verified payer may settle or decline it; only its verified requester may cancel it.
- Request settlement must reuse the P05 server-generated preview and final confirmation path. A confirmation nonce is checked against the request payer before it is removed from the request binding.
- P10-R1 supports personal payees only. Pending requests exclude both participants from stale-account cleanup. Stable request identifiers are idempotent only for an identical immutable request payload; conflicting reuse is rejected.
- Requester blocks are a payer-owned durable privacy preference. Preference-management commands and client notifications are intentionally deferred rather than broadening the required command surface.

## P10-R2 wallet Requests tab | 2026-12-11

- Protocol version 4 carries bounded request views only after optional-client negotiation. The server derives the actor from the connection and resolves every displayed counterparty from known server identities.
- Review-payment is deliberately distinct from request selection and final confirmation. It uses the P05 preview boundary, including fee calculation and source-account authorization, so it cannot silently debit a payer.
- Online recipients receive a vanilla chat notification after a durable request creation. The server never sends an optional-client payload to an unnegotiated recipient.

## P10-T1 trade escrow safety gate | 2026-12-11

- Trade escrow is blocked. The current ledger force boundary and Minecraft inventory/player-NBT persistence do not share an atomic commit or supported force-and-receipt protocol.
- Neither ledger-first nor inventory-first ordering can prove item conservation across a forced process stop. Marker NBT, best-effort saves, and recovery scans do not establish which persistence domain reached durable storage first, particularly for third-party inventory ownership.
- No production trade state machine, item serialization, inventory mutation, command, client payload, or GUI may be added until a loader-parity executable custody proof demonstrates no item duplication or loss at every stated crash boundary.

## ADR-0003 | Product naming (UPDATED 2026-11-13; APPROVED DISPLAY NAME)
- Official marketing/display name: `$crip` (Scrip), superseding `$hillings`, with `$` substituting for capital S.
- Recommended accessible text fallback: `Scrip`.
- Proposed safe technical identity: `scrip` mod ID, resource namespace, file prefix and `/scrip` command.
- Existing world currency configuration default `Coins` is unchanged; currency renaming was not requested.
- Scope: documentation naming, integration/command surface, future branding. No code or saves to migrate.
- See `docs/ADR-0003-PRODUCT-NAMING.md` for release checks.

**Previous naming selection:** `$hillings` was planning-only and is superseded. No persistent data migration is needed absent implementation.

## P00 implementation decisions | 2026-11-13

- The explicit $crip task and master specification govern this workspace. Earlier Worldloom instructions describe a separate project; no World State Bus or simulation architecture is introduced here.
- Implement only `common`, `forge`, and `neoforge`. Package shared compiled Java classes inside each loader jar; the common jar is not a third required runtime mod. No cross-loader or third-party integration dependencies.
- Pin Java 21, Minecraft 1.21.1, Gradle 8.14 with SHA-256 verification, Forge 52.0.30 / ForgeGradle 6.0.36, and NeoForge 21.1.172 / ModDevGradle 2.0.107. These are reproducible development baselines, not claims about the newest supported versions. The initial Forge 52.0.28 probe exposed its NightConfig shutdown hang; 52.0.30 includes the upstream fix (#10215), so it is also the minimum supported Forge version.
- `gradle.properties:mod_version` is the only product-version authority. P00 uses `0.1.0-p00`, distinct from a completed v1 release. Both metadata descriptors and artifact names derive from it.
- Technical identity `scrip` is now explicitly authorized. Display name is the literal `$crip`; `Coins` remains the default currency identity. Java package follows the specification's `com.gogleox.scrip` recommendation; ownership/public-listing review remains a release gate.
- P00 domain values are an opaque UUID `AccountId` and a nonnegative `long` `Balance`; no arithmetic, account allocation, persistence or authority decisions. `EconomyFacade` is an empty reserved boundary. `LedgerStore` belongs to P01 and is deliberately not implemented.
- Empty networking is the early optional-client baseline. Forge uses `IGNORE_ALL_VERSION` display testing. NeoForge registers no required custom payloads. No rendering/client classes or gameplay registries are linked from either entry point. This does not waive future P08 capability checks.
- A pinned test-only vanilla protocol client probes play login and reconnect without a client mod. This is narrower evidence than a graphical vanilla client or the future full client/server matrix.
- Local test-server EULA acceptance was explicitly authorized. Offline smoke servers bind only to loopback and use ignored fixture worlds. No public hosting or release is authorized.
- Project metadata follows the linked repository's existing MIT license and identifies it as MIT in both loader descriptors.
- No persisted format, journal schema or save migration is introduced in P00. Do not begin P01 until the P00 gate is resolved and the user authorizes further work.

## P01 persistence decisions | 2026-11-13

- `LedgerStore` is now the only persistence boundary for future monetary operations. Its P01 operations use opaque immutable payloads because account, claim, fee, and settlement schemas are not authorized until later packets.
- Journal format version 1 uses a length-prefixed frame containing a magic value, format version, positive sequence, UUID operation ID, UTF-8 operation type, bounded payload, and CRC-32 checksum. Replaying duplicate operation IDs, non-increasing sequences, invalid sizes, and invalid checksums fails closed.
- Journal writes use a single bounded writer and `FileChannel.force(true)`. A commit receipt is completed only after force succeeds. A failure after a write begins marks the running instance recovery-required, preventing further acknowledgements until a restart/recovery pass.
- Snapshot format version 1 and a checksummed checkpoint manifest are written through forced temporary files and published with atomic move where available, falling back to replacement move only when the platform cannot provide atomic move. Snapshot filenames carry their checkpoint sequence, so a previous verified snapshot remains available while a later checkpoint is prepared.
- A torn final journal frame is quarantined by truncating only that incomplete tail and forcing the repaired file. Corruption in a complete record, snapshot, or manifest is an operator-visible storage failure; no empty ledger is created.
- P01 adds no account, balance, claim, command, configuration, cleanup, or journal-deletion behavior. P10 remains responsible for backup, compaction and retention. P02 owns account operation payloads and transaction semantics.

## P02 account and transaction decisions | 2026-11-13

- Personal accounts use player UUID as the durable account identity. A verified name is a mutable registry attribute and is never an account key.
- `AccountLedger` owns all balance changes and uses `LedgerStore` as its only persistence boundary. It validates a request, commits one immutable operation, waits for the durable receipt, then changes both in-memory balances together.
- A transfer has a caller-supplied UUID operation identifier. Exact retries return the original receipt; reuse with different source, destination, or amount is rejected. Restart recovery rebuilds this information from the journal.
- One named currency is established by the first durable account-ledger record for a world. Reopening with another name fails rather than silently changing currency semantics.
- Account-facing history is capped at 100 entries. Permanent claim identifiers are separate durable state. Tombstone and organization type forms are represented without enabling later behavior.

## P03 commands and administrative controls | 2026-11-13

- `/scrip` is the permanent primary command namespace. It is registered independently through Forge and NeoForge command events; an existing root command is never overwritten.
- Command targets are Minecraft server-resolved game profiles and are accepted only if their UUID already maps to a ledger-known account. Names are display and lookup aids only; no command accepts a user-supplied UUID.
- Administrative commands require server permission level 2. The command adapter derives the acting player identity from the authenticated command source; non-player administrative execution records the fixed `console` principal.
- P03 introduces durable `admin-adjust` and `account-freeze` journal operations rather than any command-owned balance or freeze state. Administrative audit history is bounded to 1,000 newest records. This does not authorize maintenance cleanup, compaction, organization banking, or integration rewards.
- Aliases are bounded, opt-in server startup configuration through `scrip.command.aliases`. Invalid labels, the protected `scrip` label, duplicates, and existing root-command collisions cannot replace another mod command; collisions produce a server warning.

## P04 organization banking | 2026-11-13

- Organization IDs and their account IDs are independently generated UUIDs. Organization balances are ledger-owned assets and are never derived from, inherited by, or swept to an owner's personal account.
- P04 has exactly three fixed roles: `OWNER`, `MANAGER`, and `MEMBER`. The ledger enforces all role checks itself; external callers and future clients may request an action but cannot provide or select their own authority.
- Generic `transfer` rejects organization endpoints. Only `depositToOrganization` and `spendOrganizationFunds` can reach an organization account, and each checks durable membership immediately before invoking the same atomic transfer engine.
- Creation, invitation, acceptance, removal, and role changes are forced journal operations with a bounded organization administrative audit. The sole owner cannot be removed or demoted, preventing an orphaned active organization account.
- Ownership succession and organization dissolution remain explicitly unresolved. P04 validates a transfer request but returns `POLICY_UNRESOLVED` without persisting a role or balance change. No irreversible fallback is authorized.

## P03-M administrative maintenance controls | 2026-11-14

- Maintenance configuration is durable ledger state, not a client setting or an ad hoc file. Defaults are enabled, 365 inactivity days, 24 interval hours, and a 100-account bounded preview batch; supported input ranges follow `MAINTENANCE_AND_CLEANUP.md`.
- P03-M preview and journal commands are read-only. They never close accounts, change balances, write snapshots, compact journal data, schedule work, or run cleanup automatically.
- The command layer requires server permission level 2 and routes to ledger-owned configuration, preview, and verification methods. Reserved `run` commands explicitly return `NOT_IMPLEMENTED` until P10-M.
- Current exclusion evidence is limited to states implemented by the server ledger. Protected, pending-settlement, and financial-hold reasons are retained as explicit report categories with zero count until their producers are separately authorized and implemented.

## P05 fees and payment confirmation | 2026-11-14

- Payment policy permits exactly one fee mode: disabled, flat, or percentage basis points. Fee combinations remain disabled until separately approved.
- A durable non-spendable fee reserve records collected fees so payment settlement conserves value without choosing the pending burn-versus-treasury policy.
- Confirmations are server-generated, memory-resident, single-use previews. They are not persisted or client-created; a crash safely requires a new preview while any committed payment is recovered from the journal.
- The confirmation threshold is 2,000 Coins based only on payment amount. Policy revision changes, account lifecycle changes, organization-role changes, balance changes, expiration, and nonce reuse invalidate final settlement.

## P06 gameplay rewards and starter grants | 2026-11-14

- Reward configuration and issuance belong to the durable account ledger. A reward credit and its permanent one-time claim, when required, are one forced journal operation; claims remain outside maintenance and compaction policy.
- Every reward source defaults to disabled. Rewards use nonnegative whole currency units; a zero amount cannot create a claim. The initial allowance defaults to zero and supports `FIRST_JOIN` or `STARTER_KIT`, with the selected mode as the sole eligible trigger.
- Gameplay adapters must submit server-observed eligibility facts. The reward domain never accepts client assertions. A generic optional external-source contract is provided, but concrete FTB Quests and Serilum adapters remain P07 work and are not inferred from undocumented APIs.
- Active playtime is measured by a bounded scheduler-owned accumulator, not a per-player tick-time ledger write. AFK observation remains a loader integration responsibility; unobserved/inactive seconds must not be submitted.

## P07-A public economy API | 2026-11-14

- `EconomyService` version 1 is the sole public integration boundary. It is Java 21 and loader-neutral, immutable at its inputs/outputs, asynchronous at its public operations, and contains no mutable ledger/storage exposure.
- Trusted reward source IDs are explicitly registered by server-owned bootstrap code and have a positive maximum issue amount. The command bridge is operator-restricted and can use only sources marked command-enabled.
- Integration reward idempotency persists the entire request identity. Same source/claim/recipient/amount is a replay-safe duplicate; a reused source/claim with different recipient or amount is a conflict. Events are emitted only after the forced operation returns.

## P07-B Serilum Starter Kit | 2026-11-14

- The adapter is command-context integration only. Source inspection establishes that Starter Kit runs kit-file commands as the server with the recipient as `@s`; $crip relies on that entity context and independently verifies recipient equality.
- The static command-file marker is never an identity or claim key. $crip derives the permanent `starter_grant:<UUID>` claim, and requires configured `STARTER_KIT` mode and exact configured amount. This prevents first-join plus kit double payment.
- Starter Kit and Collective are optional discovery signals, not compile dependencies. The source-verified mechanism is not advertised as a fully verified binary matrix until the pinned target pair runs on both loaders.

## P07-C FTB Quests command rewards | 2026-11-14

- FTB Quests Command Reward is a NeoForge-only optional integration. Its verified 1.21.1 source creates the command context from the claiming `ServerPlayer`; `$crip` resolves `@s` from that context and does not trust the name-only `{p}` replacement.
- A static validated `quest-id:reward-id` pair plus the server-resolved player UUID forms the durable once-only claim. Duplicate callbacks, relog, restart, and rename cannot issue again.
- Repeatable claims and team-wide payouts are not implemented. The command reward has no verified unique occurrence field, and its team metadata does not direct $crip to enumerate or pay members.

## P07-D first-party shop economy provider | 2026-11-14

- `ShopEconomyPort` version 1 is a money-only contract for a separate trusted server product. Pricing input is designated server-provided; the port has no client endpoint and does not implement a shop.

## P07-E third-party shop authority | 2026-11-14

- Reject dual-wallet synchronization. A third-party shop may become an adapter target only when a pinned loader-specific artifact documents a server-authoritative external-provider boundary that lets `$crip` retain the sole balance ledger.
- Money & Sign Shops `1.0.2`, Q Shop `1.8.5` for NeoForge 1.21.1, and SmartShopMode `1.8.0` for Forge/NeoForge 1.21.1 are **NOT SUPPORTED AS DIRECT ECONOMY ADAPTER** after public-interface review. No adapter, reflection hook, dependency, or mirrored store is permitted from this result.

## P07-F ChunkLock tax payments | 2026-11-14

- `TaxPaymentPort` version 1 is the optional money-only consumer boundary for a separate tax authority. Durable invoice/period idempotency, payer authorization, fees, freezing, organization spending authority, and atomic journal commit belong to `$crip`; all property and unpaid-tax policy belongs to ChunkLock.
- Do not compile a ChunkLock adapter, add a dependency, or infer a public hook until a Minecraft 1.21.1 loader-specific artifact and server-side API are pinned and verified. Current public research found only a Forge 1.20.1 “Chunk Lock” release, which is not a supported target.

## P08 optional-client networking | 2026-11-23

- The shared protocol has version 1, an 8 KiB request bound, a per-connection negotiated capability record, a ten-second 20-request limit, and a bounded replay window. The connection identity supplies the actor; request values never establish ownership or permission.
- Optional Forge and NeoForge server-bound handshakes use protocol version 1 and carry only declared client capabilities. They are optional, so unmodified clients retain command access and receive no optional payload.
- The server dispatcher filters selected accounts and bounded history through current server authorization, and sends payment preview, confirmation, and cancellation through the existing server-authoritative payment service. It never exposes ledger state or accepts a client balance mutation.
- Handshake senders and response consumers are physical-client-only; dedicated-server adapters never load them. A strict shared codec owns the bounded request/response representation, while each loader owns only registration and transport. Matching Forge and NeoForge clients have completed the negotiated wallet-open request/response exchange with packaged servers.
- A reservation is durable state, not a balance lock. Settlement is the sole debit point and always revalidates current authorization, freeze state, balance, fee policy, and confirmation eligibility.
- Payment, settlement state, and compensation use stable operation identifiers. Crash recovery relies on idempotent retry. Failed delivery cannot be made atomic with the ledger; refund is a compensating transaction, and insufficient seller funds require explicit reconciliation.
