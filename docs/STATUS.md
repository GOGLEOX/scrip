# $crip | Implementation Status

**Product:** `$crip` / technical ID `scrip` / in-game default currency `Coins` (unchanged).
**P03 authoritative update (2026-11-13):** P03 PASS. Server-side player and administrative commands, durable administrative audit, and frozen-account enforcement are verified.
**P04 authoritative update (2026-11-13):** P04 organization banking implementation is complete and verified.
**P03-M authoritative update (2026-11-14):** P03-M administrative maintenance configuration and read-only inspection controls are complete and verified.
**P05 authoritative update (2026-11-14):** P05 fees and server-authoritative payment confirmations are complete and verified.
**P06 authoritative update (2026-11-14):** P06 gameplay reward and starter-grant foundation is complete and verified.
**P07-A authoritative update (2026-11-14):** P07-A public economy API and integration bridge is complete and verified.
**P07-B authoritative update (2026-11-14):** P07-B optional Serilum Starter Kit command bridge is complete. Exact Starter Kit+Collective binary-pair testing remains a release-matrix blocker.
**P07-C authoritative update (2026-11-14):** P07-C optional FTB Quests NeoForge command bridge is complete. Exact FTB Quests binary-pair testing remains a release-matrix blocker.
**P07-D authoritative update (2026-11-14):** P07-D first-party shop economy provider contract is complete and verified.
**P07-E authoritative update (2026-11-14):** P07-E third-party shop research is complete. No candidate has a verified delegated-economy provider interface, so no adapter was implemented. Packaged-server smoke verification is blocked by a host loopback-selector failure before mod initialization.
**P07-F authoritative update (2026-11-14):** P07-F optional ChunkLock tax-payment contract is complete. No compiled ChunkLock adapter is included because a compatible 1.21.1 artifact and public hook are unverified. Stop after P07-F.
**P08 authoritative update (2026-11-26):** P08 is complete. The optional wallet protocol (now version 3) uses strict bounded wire codecs, server-authenticated dispatch, replay/rate/size enforcement, and optional Forge/NeoForge transports. Real matching Forge and NeoForge client-to-packaged-server connections completed negotiation and received wallet snapshots; unmodified reconnect probes passed on both loaders.
**P09 authoritative update (2026-11-27):** P09 is complete and verified. The optional wallet, HUD, keyboard shortcut, and command entry point remain client presentation only; all account state and payments are server-authoritative. Matching Forge and NeoForge clients each joined their corresponding local packaged dedicated server, negotiated the optional wallet protocol, received a `WALLET_SNAPSHOT`, and opened the wallet. Forge validation also covered payment preview/confirmation, durable adjustment refresh, chat-visible HUD rendering, history scrolling, HUD preferences, window movement, and bounded resizing. The NeoForge registration now makes the optional server-bound payloads explicitly public and version-aligned, preventing the prior `wallet_hello may not be sent to the server` login disconnect.
**Current:** P10-T1 is blocked by the mandatory cross-storage custody safety gate. The server command fallback remains available by design.
**Technical baseline:** Minecraft Java 1.21.1, Java 21, Forge and NeoForge.
**Next permitted packet:** NONE. P10-T2 and P11 are blocked until P10-T1 produces the required executable custody proof.
**Approved backend:** Durable in-memory snapshot + append-only forced journal (ADR-0001 ACCEPTED); SQLite not in v1.  
**Approved maintenance scope:** Configurable automatic stale-account cleanup and admin preview/run/status/config, journal compact/verify (ADR-0002).  
**Named integrations:** Serilum Starter Kit Forge+NeoForge, FTB Quests NeoForge 1.21.1, future first-party GOGLEOX shop hook both, ChunkLock objective and generic bridge.

**P10 verification (2026-12-01): PASS.** Storage-level verified local backups, offline restore validation, versioned checkpoint serialization, newer-schema rejection, asynchronous administrator backup create/status/verify commands, bounded automatic scheduling, and verified backup retention are implemented and covered by regression tests. Account checkpoints are versioned GZIP serializers with a separately enforced 64 MiB checkpoint bound. Journal segment retirement and automated stale-account closure remain deliberately unavailable until P10-M, where the required backup/checkpoint gate and closure invariants are implemented.

**P10-M verification (2026-12-01): PASS.** Bounded automatic cleanup and administrator `cleanup run` close only zero-balance, inactive, offline, unfrozen personal accounts with no organization membership or unsettled shop settlement. Every closure is a forced tombstone that preserves claims and known UUID identity; a later verified login or incoming payment reactivates the account without a new starter grant. Administrator compaction creates a verified checkpoint and backup before retiring only checkpointed frames. Forge and NeoForge use dedicated maintenance schedulers rather than tick-thread disk work.

**P10-R1 verification (2026-12-05): PASS.** Durable personal payment requests have UUID-bound requester/payer identities, explicit pending/paid/declined/cancelled/expired lifecycle records, bounded inbox/outbox views, seven-day expiry, and forced journal persistence. Creation is idempotent for a trusted stable request UUID; conflicting reuse is rejected. Payers alone can pay or decline, requesters alone can cancel, and payment execution uses the existing server-generated P05 preview/fee/confirmation flow. Pending requests block cleanup for both parties and persist through restart, checkpoint compaction, and verified backup recovery. The required vanilla-client commands are `/scrip request create`, `inbox`, `outbox`, `pay`, `decline`, and `cancel`.

**P10-R2 verification (2026-12-11): PASS.** The optional wallet protocol is version 4 and includes a sixth Requests tab with bounded (32-record) incoming/outgoing views, request creation, source-account selection, review/confirmation, decline, cancellation, and scrolling. Server-only request identity, P05 fees/confirmation, existing replay/rate limits, and vanilla chat fallback are preserved. `:common:test`, both loader builds, and artifact verification passed. Matching Forge and NeoForge clients each connected to their corresponding local dedicated server, negotiated protocol 4, opened Requests, and displayed the creation controls without a protocol disconnect.

**P10-T1 assessment (2026-12-11): BLOCKED.** The required forced-crash proof cannot be established with the current separate ledger-journal and Minecraft inventory/player-NBT persistence domains. There is no supported atomic commit or durable inventory-mutation receipt spanning both stores. Ledger-first custody can duplicate an item after a crash; inventory-first custody can lose it. No trade implementation was added. See `TRADE_ESCROW_SAFETY.md`. P10-T2 and P11 remain blocked.

## Suggested settings, not yet code
365-day inactivity, every 24 hours, auto enabled, bounded batch; zero-balance personal accounts only. Positive-balance and organization-related accounts are not automatically closed. Journal segments compacted only after verified durable snapshot. See `docs/MAINTENANCE_AND_CLEANUP.md`.

## Verified implementation evidence

Executed locally on Java 21 (2026-11-13):

- `./gradlew.bat :common:test --configure-on-demand --console=plain`: **PASS**, nine tests, zero failures. Actual output included `BUILD SUCCESSFUL in 22s` and `3 actionable tasks: 3 executed`.
- `npm ci --prefix scripts/probe --no-audit --no-fund`: **PASS**, pinned test-only vanilla protocol dependency installation.
- `node --check scripts/probe/vanilla.cjs` and `python -m py_compile scripts/server-smoke.py`: **PASS**, syntax checks only.
- `./gradlew.bat build verifyArtifacts --console=plain`: **PASS** after pinning Forge 52.0.30 and NeoForge 21.1.172. Both artifacts reported matching `$crip`/`scrip` metadata and `0.1.0-p00`, Java 21 bytecode, shared classes, and loader isolation. Output: `BUILD SUCCESSFUL in 50s`.
- `python scripts/server-smoke.py forge --accept-eula --probe --production --timeout 180`: **PASS** on the packaged Forge jar; observed server hook, Minecraft `Done` marker, two vanilla protocol logins without a client mod, clean world save and process exit.
- `python scripts/server-smoke.py neoforge --accept-eula --probe --production --timeout 180`: **PASS** with the same criteria on the packaged NeoForge jar.
- `python scripts/server-smoke.py neoforge --accept-eula --probe --timeout 180`: **PASS** development-run check. Forge 52.0.30 development run also passed earlier. Its initial 52.0.28 smoke reached readiness but hung at shutdown; the Forge release changelog identifies this as the NightConfig FileWatcher issue fixed in 52.0.30. P00 pins the fixed release.
- CI workflow exists but has not run on a remote service. P00 is committed as a development checkpoint on `foundry/p00-foundation`; no release artifact is published.
- `./gradlew.bat :common:test --console=plain`: **PASS**, 21 tests with zero failures/errors: 12 journal/snapshot tests and 9 P00 domain tests. Journal evidence includes forced-restart replay, concurrent serialization, duplicate operation rejection, append/force/disk-full/read-only injected failures, torn-tail repair, corrupt-record and snapshot-checksum fail-closed behavior, checkpoint replay, and interrupted snapshot creation/replacement.
- `./gradlew.bat build verifyArtifacts --console=plain`: **PASS**. Both loader jars compiled and passed metadata, Java 21 bytecode, shared-class, and loader-isolation verification. Output: `BUILD SUCCESSFUL in 6s`.
- Packaged Forge and NeoForge dedicated-server checks both passed startup and the vanilla protocol reconnect probe after P01 packaging.

Build environment required a local `jdk.net.unixdomain.tmpdir` override after Java's default temporary socket location failed with `Unable to establish loopback connection`. This setting is local only; no machine-specific paths are in project configuration. The wrapper pins Gradle 8.14 and its official SHA-256 checksum. Initial Minecraft dependency downloads are large.

P01 persistence format version 1 exists: framed journal operations plus verified snapshots and manifests. It deliberately carries opaque payloads and does not define accounts, balances, transfers, claims, or configuration. Follow `P00_VERIFICATION.md` for loader setup and the common test suite for storage fault cases.

## Stop conditions
- P00: loader jars or optional-client viability unverifiable.
- P01: forced append+checksum+replay/checkpoint cannot survive fault tests.
- P03-M: non-admin can invoke maintenance or preview mutates state.
- P10-M: cleanup can drop Coins/claims/settlements or journal segment removed before verified checkpoint.
- P07-B: Serilum lacks secure actual kit-claim command context.
- P07-C: FTB Quests lacks stable claim identity or execution authorization for chosen payout semantics.
- P07-D: payment and inventory delivery cannot reconcile safely.

## Development handoff rules
Record changed files, exact test commands/results, blockers, format/schema changes and next authorized packet. Do not invent test results. P01 is complete. P02 may define account operations and use `LedgerStore`; it must preserve the P01 force-before-acknowledgement boundary.

## P02 implementation record

**P02 verification: PASS. Next permitted packet: P03 commands and administrative controls.**

`./gradlew.bat :common:test --no-daemon --console=plain` passed with 26 tests and zero failures. `./gradlew.bat build verifyArtifacts --no-daemon --console=plain` passed and verified both P02 jars. Packaged Forge and NeoForge dedicated-server probes both passed startup, clean shutdown, and two vanilla-client reconnects.

Historical pre-verification note (superseded by the P02 PASS record above): `AccountLedger` provides UUID-keyed personal accounts, durable verified-player registry entries, indexed account lookup, one world-local currency definition, lifecycle representation, bounded per-account history, permanent claim markers, and replay reconstruction. Transfers and internal adjustments use checked signed 64-bit arithmetic and a single serialized writer. A transfer becomes visible only after the journal receipt and carries its complete debit-and-credit intent in one operation. Exact operation retries are idempotent; conflicting reuse is rejected.

Historical preliminary test note (superseded by the P02 PASS and P03 verification records): the common production and test sources compiled with Java 21, and the JUnit launcher executed 26 tests with 26 successes and zero failures before the later complete Gradle and dedicated-server verification.

## P03 implementation record

**P03 verification: PASS. Phase 4 is not authorized.**

The command tree supplies `/scrip balance`, `/scrip balance <player>`, `/scrip pay <player> <amount>`, and `/scrip history`, plus permission-level-2 `/scrip admin balance|grant|deduct|freeze|unfreeze|audit`. Player profiles are validated by the logical server and then by known UUID account identity, so unknown recipients are rejected while previously joined offline recipients and renamed players remain resolvable. Every balance mutation reaches `AccountLedger`; administrative mutations use durable attributable records. Frozen source accounts cannot pay.

Aliases use the bounded `scrip.command.aliases` JVM property. Conflicting commands are left untouched and reported as warnings. No GUI, HUD, organization banking, confirmation flow, rewards, cleanup execution, or journal compaction was introduced.

Verified locally on Java 21 (2026-11-13): common tests passed with 29 tests and zero failures after applying the documented local loopback transport override. The full build and artifact verification compiled both loader command adapters and passed. Production dedicated-server smoke checks for Forge and NeoForge each reached readiness, shut down cleanly, and completed two vanilla-client reconnects with no client mod installed. A development Forge run remains blocked by a local ModLauncher `jopt.simple` module-resolution fault; the packaged Forge dedicated-server check passed.

## P04 implementation record

**P04 verification: PASS. Phase 5 is not authorized.**

Organization creation, owner assignment, invitations, acceptance, deposits, manager spending, membership changes, role boundaries, direct-API authorization rejection, restart replay, failed-transfer consistency, and concurrent organization payments are covered by common tests. Organizations are immutable with respect to ownership transfer and dissolution in this packet: the owner cannot be removed or demoted, and an ownership-transfer request returns a documented policy blocker without state change.

P04 adds no GUI, custom permissions, loans, interest, taxation, shop inventory, or automatic organization deletion. Common tests passed with 32 tests and zero failures. Forge and NeoForge P04 artifacts both passed build verification and packaged dedicated-server smoke checks, including the vanilla-client reconnect probe.

## P03-M implementation record

**P03-M verification: PASS. Stop after P03-M.**

Implemented administrator-only maintenance controls for durable cleanup configuration, read-only eligibility previews, and journal inspection. Defaults are enabled, 365 days inactivity, 24 hours interval, and 100 accounts per preview. The preview is bounded and reports eligibility plus explicit exclusions; it does not write or alter ledger data. `cleanup run` and `journal compact run` return `NOT_IMPLEMENTED`.

Maintenance regression coverage verifies configuration validation and restart persistence, cutoff boundaries, positive-balance/frozen/organization exclusions, bounded large-account previews, and no-change preview/journal inspection. Common tests passed with 35 tests and zero failures; packaged Forge and NeoForge dedicated-server smoke checks both passed with the vanilla-client reconnect probe. Actual cleanup, deletion, scheduler work, compaction, balance forfeiture, and Phase 6 work remain excluded.

## P05 implementation record

**P05 verification: PASS.**

P05 adds disabled-by-default flat or rounded-percentage fees, durable fee reserve accounting, server-generated payment previews, single-use expiring confirmation nonces, and `/scrip confirm` fallback. Preview and confirmation bind actor, source, recipient, amount, fee, policy revision, and expiry, then revalidate authorization and balance at settlement. No loan, interest, transfer-limit, combined-fee, GUI, or shop handling was added.

## P06 implementation record

**P06 verification: PASS.**

P06 adds durable, disabled-by-default configuration for advancement, verified mob-kill, conservative mining, observed active-playtime, and optional external quest/job reward sources. Issuance is ledger-owned and atomic with its source record and permanent one-time claim. Starter grants are UUID-claimed, default to zero, and support mutually exclusive first-join and future starter-kit trigger modes. First-join processing runs after the server has registered a verified player account; kit mode withholds payment until a compatible trusted trigger is supplied.

Verification on Java 21: `:common:test` passed 40 tests with zero failures; `build verifyArtifacts` passed and verified the Forge and NeoForge P06 jars; packaged Forge and NeoForge dedicated-server smoke checks each reached readiness and passed the vanilla protocol reconnect probe without a client mod. Common tests cover duplicate advancement prevention, invalid kill and placement-derived mining exclusion, interval playtime issuance, disabled categories, starter triggers, duplicate grant prevention, restart replay, and rename-safe UUID claims. No FTB Quests or Serilum adapter, GUI, jobs system, shop functionality, or P07 work is included.

## P07-A implementation record

**P07-A verification: PASS. Stop after P07-A.**

The public version-1 `EconomyService` provides asynchronous immutable account, organization, history, authorization, transfer, adjustment, and trusted reward operations without exposing the ledger. Trusted reward claims are durable and parameter-bound; identical retries do not issue again, conflicting reuse fails, and post-commit listeners fire only after journal durability. `/scrip integration reward` is permission-level-2-only, validates its source, claim, known recipient, positive amount, and source maximum.

The integration-consumer regression suite uses only the public API and covers transfer, frozen-account denial, organization authorization, unauthorized adjustments, durable duplicate/conflicting rewards, and restart replay. No shop, FTB, Serilum, ChunkLock, GUI, or further P07 work is included.

Verification on Java 21: `:common:test` passed 44 tests with zero failures; `build verifyArtifacts` verified both P07-A loader artifacts; packaged Forge and NeoForge dedicated-server checks each reached readiness and passed the vanilla protocol reconnect probe without a client mod.

## P07-B implementation record

**P07-B verification: PASS with release-matrix blocker. Stop after P07-B.**

P07-B implements an optional, command-on-kit bridge without compiling against Serilum. Both loaders detect the `starterkit` and `collective` pair; a missing pair rejects kit grants and leaves normal server operation unchanged. The only accepted kit path is the documented server command context with `@s` resolving to the recipient entity. It validates that context, the exact configured amount, `STARTER_KIT` mode, and a fixed marker before using the permanent `starter_grant:<UUID>` claim.

Verification on Java 21: `:common:test` passed 45 tests with zero failures; `build verifyArtifacts` verified both P07-B loader artifacts; packaged Forge and NeoForge dedicated-server checks passed without Starter Kit or Collective and completed the vanilla reconnect probe. Common regression coverage verifies absent dependency rejection, recipient-context mismatch rejection, amount mismatch rejection, issue, duplicate reissue, restart replay, and canonical claim persistence. Source inspection verifies the Starter Kit command context; running the exact pinned Starter Kit+Collective artifacts on both loaders remains required before advertising binary compatibility.

## P07-C implementation record

**P07-C verification: PASS with release-matrix blocker. Stop after P07-C.**

P07-C adds no FTB dependency. NeoForge detects `ftbquests` at runtime; Forge keeps the source disabled. The command reward bridge accepts only the verified player command context, static hexadecimal quest/reward IDs, a positive bounded amount, and a known account, then routes issuance through the P07-A trusted API. It derives the UUID-bound one-time claim itself. Repeatable and team-wide payouts remain unsupported by design.

Verification on Java 21: `:common:test` passed 46 tests with zero failures; `build verifyArtifacts` verified both P07-C loader artifacts; packaged Forge and NeoForge dedicated-server checks passed without FTB Quests and completed the vanilla reconnect probe. Common regression coverage verifies missing-mod rejection, invalid/mismatched command context, valid issue, duplicate callback, restart replay, and rename-safe UUID identity. Exact FTB Quests NeoForge binary installation/completion and team behavior remain release-matrix evidence required before full runtime compatibility can be claimed.

## P07-D implementation record

**P07-D verification: PASS. Stop after P07-D.**

`ShopEconomyPort` version 1 provides durable quote, reserve, settle, cancellation/refund, and lookup operations to a future separate trusted shop product. Stable settlement/payment/refund IDs prevent duplicate callbacks; payment and fee policy are revalidated at settlement; failed delivery after payment uses a compensating refund. The provider never claims inventory/journal atomicity and surfaces `REQUIRES_RECONCILIATION` when a seller cannot fund a refund.

The simulated shop consumer tests successful purchase/refund, duplicate reservation, insufficient funds, confirmation threshold, frozen buyer, organization-role removal, restart recovery, and recovery after payment commit before settlement state. Verification on Java 21: `:common:test` passed 50 tests with zero failures; `build verifyArtifacts` verified both P07-D loader artifacts; packaged Forge and NeoForge dedicated-server checks reached readiness and passed the vanilla reconnect probe. No real shop, inventory, GUI, catalog, stock, auction, tax, or separate balance implementation is included.

## P07-E implementation record

**P07-E verification: research complete; packaged-server smoke blocked. Stop after P07-E.**

P07-E is a deliberately no-code result. Public release metadata and documented interfaces were reviewed for Money & Sign Shops `dicemcmm-1.0.2.jar` (NeoForge, Minecraft 1.21–1.21.1), Q Shop `qshop-neoforge-1.21.1-1.8.5.jar`, and SmartShopMode `shopmod-1.8.0` Forge/NeoForge Minecraft 1.21.1 artifacts. Money & Sign Shops' inspected upstream source exposes direct mutation of its own saved wallet; Q Shop and SmartShopMode publish internal-currency shop behavior but no documented external-provider or delegated atomic-settlement API.

All three are therefore **NOT SUPPORTED AS DIRECT ECONOMY ADAPTER**. $crip adds no hard dependency, reflection hook, external wallet mutation, mirrored database, or claimed buy/sell/refund behavior.

Verification on Java 21: `:common:test --rerun-tasks` completed successfully with 50 tests and zero failures; `build verifyArtifacts` completed successfully and verified `0.1.0-p07-e` Forge and NeoForge artifacts. Packaged Forge and NeoForge dedicated-server smoke runs were both attempted with the new artifacts, but each failed before mod initialization while the JDK failed to establish its loopback selector connection. This is a shared host networking failure, not an observed loader or `$crip` exception; the packaged smoke and vanilla reconnect probes must be rerun in an environment with functional Java loopback selectors before release verification can be called complete.

## P07-F implementation record

**P07-F verification: contract complete; loader adapter blocked by missing compatible ChunkLock target. Stop after P07-F.**

`TaxPaymentPort` provides immutable asynchronous payment requests and typed results without exposing the ledger. The ledger journals the invoice/period identity with the tax debit, fee, recipient credit, and stable operation ID in one durable operation. Identical invoice retries are durable duplicates; changed payload reuse is rejected. Personal and authorized organization sources, insufficient funds, frozen accounts, confirmation threshold, restart replay, disabled wiring, and missing ChunkLock classes are covered by the simulated consumer tests.

Public research found only `chunklock-1.20.1-forge-v1.0.0.jar`; no Minecraft 1.21.1 ChunkLock artifact, loader target, or public integration hook has been verified. Accordingly, no ChunkLock dependency, reflection, event, command, claim, tax assessment, or enforcement code is present.

Verification on Java 21: `:common:test --rerun-tasks` completed successfully with 53 tests and zero failures; `build verifyArtifacts` completed successfully and verified `0.1.0-p07-f` Forge and NeoForge artifacts. Packaged Forge and NeoForge dedicated-server smoke runs were both attempted with the new artifacts, but each stopped before mod initialization with the same JDK loopback-selector failure (`Unable to establish loopback connection`). The vanilla reconnect probes must be rerun where Java loopback selectors work before release verification is complete.

## P08 implementation record

**P08 verification: PASS. P09 may begin only under a separate authorization.**

The Java loopback-selector failure is resolved by the documented workspace-relative temporary-socket override. The common module now provides protocol version 1, strict 8 KiB inbound bound, per-player negotiation, bounded request replay tracking, and a ten-second per-player rate limit. The server dispatcher derives actors solely from the loader connection; it permission-filters wallet snapshots, account selection, and bounded history, and only invokes existing server payment preview, confirmation, and cancellation operations.

Forge uses an optional server-side channel and NeoForge uses optional custom payload registration, preserving unmodified-client access. Physical-client-only login listeners send a bounded wallet-open request without being linked from dedicated-server adapters. Shared codec tests cover round trips plus oversized and trailing-payload rejection; session and dispatcher tests cover incompatible versions, negotiation, size limits, replay, rate limiting, and unauthorized account selection. `build verifyArtifacts` produced and verified the `0.1.0-p08` Forge and NeoForge artifacts.

Packaged Forge and NeoForge servers each reached readiness and passed the vanilla reconnect probe. Matching Forge and NeoForge development clients connected to their corresponding packaged servers, negotiated protocol version 1, issued the wallet-open request, and received a `WALLET_SNAPSHOT` response. Forge development runs load the assembled development JAR to keep the loader bootstrap class and metadata in one module; its required `jopt.simple` module version is pinned for the Minecraft 1.21.1 development runtime. No wallet GUI, HUD, or client-authoritative transaction is included.
