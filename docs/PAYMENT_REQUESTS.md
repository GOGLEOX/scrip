# Payment requests

Payment requests are server-owned invitations to pay. Creating or receiving one never reserves, debits, or mints Coins.

## Commands

- `/scrip request create <player> <amount> [memo]`
- `/scrip request inbox`
- `/scrip request outbox`
- `/scrip request pay <id>`
- `/scrip request decline <id>`
- `/scrip request cancel <id>`

Only the authenticated payer may pay or decline. Only the authenticated requester may cancel. A request payment uses the same server-generated fee preview and confirmation flow as `/scrip pay`; payments of 2,000 Coins or more return a nonce for `/scrip confirm <nonce>`.

Request identity, lifecycle transitions, expiry, and payer-owned requester blocks are forced journal operations. A trusted server caller can retry creation with the same request UUID: the same requester, payer, payee, amount, and memo return the stored request; a conflicting reuse is rejected. Pending requests survive restart and checkpoint compaction, are bounded to 100 entries per participant, and prevent cleanup of either participant. Personal payees are the only supported destination in this packet.

Requests use a seven-day lifetime and printable 120-character maximum memo. A payer may maintain a durable block preference for a requester through the server service; a blocked requester cannot create a new request. The current command fallback intentionally exposes only the required create/list/pay/decline/cancel workflow. Preference management and UI notification are reserved for a separately authorized client/API packet.

## Optional wallet Requests tab (P10-R2)

Protocol version 4 adds a bounded, server-filtered Requests page for negotiated optional clients. It carries at most 32 incoming or outgoing request views, each exposing only the permitted counterparty display name, amount, sanitized memo, timestamps, lifecycle status, and direction. The client cannot choose a requester or payer UUID: it supplies a verified payer name only when creating a request, while the server derives the acting player from its connection.

Reviewing an incoming request performs the normal P05 server-side payment preview from the selected authorized source account. No request action debits currency until the existing confirmation path completes; requests of 2,000 Coins or more return the normal confirmation preview and require a separate confirmation click. A completed request refreshes the payer's incoming page. Online recipients receive a vanilla chat notice, so this feature remains discoverable without the optional client mod; no optional payload is sent to an unnegotiated client.
