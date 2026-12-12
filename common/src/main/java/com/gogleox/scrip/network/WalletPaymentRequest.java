package com.gogleox.scrip.network;

import com.gogleox.scrip.request.PaymentRequestStatus;
import java.util.Objects;
import java.util.UUID;

/** Bounded, server-filtered payment-request projection for an optional wallet client. */
public record WalletPaymentRequest(UUID id, String counterpartyName, long amount, String memo,
                                   long createdAtMillis, long expiresAtMillis, PaymentRequestStatus status,
                                   boolean incoming) {
    public WalletPaymentRequest {
        Objects.requireNonNull(id,"id"); Objects.requireNonNull(counterpartyName,"counterpartyName");
        Objects.requireNonNull(memo,"memo"); Objects.requireNonNull(status,"status");
        if(counterpartyName.length()>16||memo.length()>120||amount<=0||expiresAtMillis<=createdAtMillis)throw new IllegalArgumentException("Invalid payment request view");
    }
}
