package com.gogleox.scrip.network;

import com.gogleox.scrip.account.AccountId;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Immutable optional-client request. The actor identity is always supplied by the server transport. */
public record WalletRequest(long requestId, WalletProtocol.Request type, Optional<AccountId> account,
                            Optional<AccountId> recipient, Optional<String> recipientName, long amount, Optional<UUID> confirmationNonce,
                            int historyLimit, Optional<String> memo) {
    public WalletRequest {
        Objects.requireNonNull(type, "type");
        account = account == null ? Optional.empty() : account;
        recipient = recipient == null ? Optional.empty() : recipient;
        recipientName = recipientName == null ? Optional.empty() : recipientName.filter(value -> value.length() <= 16 && value.matches("[A-Za-z0-9_]+"));
        confirmationNonce = confirmationNonce == null ? Optional.empty() : confirmationNonce;
        memo = memo == null ? Optional.empty() : memo.filter(value -> value.length() <= 120 && value.chars().allMatch(character -> character >= 32 && character < 127));
    }
    public WalletRequest(long requestId, WalletProtocol.Request type, Optional<AccountId> account, Optional<AccountId> recipient, Optional<String> recipientName, long amount, Optional<UUID> confirmationNonce, int historyLimit) { this(requestId,type,account,recipient,recipientName,amount,confirmationNonce,historyLimit,Optional.empty()); }
    public WalletRequest(long requestId, WalletProtocol.Request type, Optional<AccountId> account, Optional<AccountId> recipient, long amount, Optional<UUID> confirmationNonce, int historyLimit) { this(requestId,type,account,recipient,Optional.empty(),amount,confirmationNonce,historyLimit,Optional.empty()); }
    public static WalletRequest open(long requestId) { return new WalletRequest(requestId, WalletProtocol.Request.OPEN_WALLET, Optional.empty(), Optional.empty(), Optional.empty(), 0, Optional.empty(), 0, Optional.empty()); }
    public static WalletRequest previewByName(long requestId, AccountId source, String recipientName, long amount) { return new WalletRequest(requestId,WalletProtocol.Request.PREVIEW_TRANSFER,Optional.of(source),Optional.empty(),Optional.ofNullable(recipientName),amount,Optional.empty(),0,Optional.empty()); }
    public static WalletRequest requestPage(long requestId, boolean incoming) { return new WalletRequest(requestId,WalletProtocol.Request.REQUEST_PAYMENT_REQUESTS,Optional.empty(),Optional.empty(),Optional.of(incoming?"in":"out"),0,Optional.empty(),0,Optional.empty()); }
    public static WalletRequest createRequest(long requestId,String payerName,long amount,String memo) { return new WalletRequest(requestId,WalletProtocol.Request.CREATE_PAYMENT_REQUEST,Optional.empty(),Optional.empty(),Optional.ofNullable(payerName),amount,Optional.empty(),0,Optional.ofNullable(memo)); }
    public static WalletRequest requestAction(long requestId,WalletProtocol.Request type,Optional<AccountId> source,UUID paymentRequestId) { return new WalletRequest(requestId,type,source,Optional.empty(),Optional.empty(),0,Optional.of(paymentRequestId),0,Optional.empty()); }
}
