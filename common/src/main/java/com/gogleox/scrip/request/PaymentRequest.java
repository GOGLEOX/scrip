package com.gogleox.scrip.request;

import com.gogleox.scrip.account.AccountId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable server-owned request; it is never itself a debit or reservation. */
public record PaymentRequest(UUID id, UUID requesterId, UUID payerId, AccountId payeeAccount, long amount, String memo, Instant createdAt, Instant expiresAt, PaymentRequestStatus status) {
    public PaymentRequest { Objects.requireNonNull(id);Objects.requireNonNull(requesterId);Objects.requireNonNull(payerId);Objects.requireNonNull(payeeAccount);Objects.requireNonNull(memo);Objects.requireNonNull(createdAt);Objects.requireNonNull(expiresAt);Objects.requireNonNull(status);if(amount<=0||memo.length()>120||!expiresAt.isAfter(createdAt))throw new IllegalArgumentException("Invalid payment request"); }
}
