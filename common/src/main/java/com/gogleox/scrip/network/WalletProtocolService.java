package com.gogleox.scrip.network;

import com.gogleox.scrip.account.AccountId;
import com.gogleox.scrip.account.AccountSnapshot;
import com.gogleox.scrip.command.CommandService;
import com.gogleox.scrip.payment.PaymentResult;
import com.gogleox.scrip.request.PaymentRequest;
import com.gogleox.scrip.request.PaymentRequestResult;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** Server-side protocol dispatcher. It accepts only transport-authenticated actors and performs no client-authoritative mutation. */
public final class WalletProtocolService {
    private final ProtocolSessionRegistry sessions;
    private final CommandService commands;

    public WalletProtocolService(ProtocolSessionRegistry sessions, CommandService commands) {
        this.sessions = Objects.requireNonNull(sessions); this.commands = Objects.requireNonNull(commands);
    }
    public CompletionStage<WalletResponse> handle(UUID actor, WalletRequest request, int encodedBytes, long now) {
        Objects.requireNonNull(actor); Objects.requireNonNull(request);
        Optional<WalletProtocol.Error> accepted = sessions.accept(actor, request.requestId(), encodedBytes, now);
        if (accepted.isPresent()) return CompletableFuture.completedFuture(WalletResponse.error(request.requestId(), accepted.get()));
        return CompletableFuture.completedFuture(dispatch(actor, request));
    }
    private WalletResponse dispatch(UUID actor, WalletRequest request) {
        return switch (request.type()) {
            case OPEN_WALLET -> new WalletResponse(request.requestId(), WalletProtocol.Response.WALLET_SNAPSHOT, commands.balance(actor), Optional.empty(), List.of(), commands.accessibleAccounts(actor), Optional.empty(), Optional.empty());
            case SELECT_ACCOUNT -> account(request, actor);
            case REQUEST_HISTORY -> history(request, actor);
            case PREVIEW_TRANSFER -> preview(request, actor);
            case CONFIRM_TRANSFER -> confirm(request, actor);
            case CANCEL_PREVIEW -> cancel(request, actor);
            case REQUEST_PAYMENT_REQUESTS -> requestPage(request,actor);
            case CREATE_PAYMENT_REQUEST -> createRequest(request,actor);
            case PAY_PAYMENT_REQUEST -> payRequest(request,actor);
            case DECLINE_PAYMENT_REQUEST -> transitionRequest(request,actor,false);
            case CANCEL_PAYMENT_REQUEST -> transitionRequest(request,actor,true);
            // Preferences are retained by the optional client, not sent to the ledger or shared with other players.
            case UPDATE_PREFERENCE -> new WalletResponse(request.requestId(), WalletProtocol.Response.NOTIFICATION, Optional.empty(), Optional.empty(), List.of(), commands.accessibleAccounts(actor), Optional.empty(), Optional.of("ACCEPTED"));
        };
    }
    private WalletResponse account(WalletRequest request, UUID actor) {
        return request.account().map(account -> commands.accountForActor(actor, account)
                .map(value -> new WalletResponse(request.requestId(), WalletProtocol.Response.WALLET_SNAPSHOT, Optional.of(value), Optional.empty(), List.of(), commands.accessibleAccounts(actor), Optional.empty(), Optional.empty()))
                .orElseGet(() -> WalletResponse.error(request.requestId(), WalletProtocol.Error.UNAUTHORIZED)))
                .orElseGet(() -> WalletResponse.error(request.requestId(), WalletProtocol.Error.MALFORMED));
    }
    private WalletResponse history(WalletRequest request, UUID actor) {
        if (request.account().isEmpty() || request.historyLimit() < 1 || request.historyLimit() > 100) return WalletResponse.error(request.requestId(), WalletProtocol.Error.MALFORMED);
        AccountId account = request.account().get();
        if (commands.accountForActor(actor, account).isEmpty()) return WalletResponse.error(request.requestId(), WalletProtocol.Error.UNAUTHORIZED);
        return new WalletResponse(request.requestId(), WalletProtocol.Response.HISTORY_PAGE, Optional.empty(), Optional.empty(), commands.historyForActor(actor, account, request.historyLimit()), commands.accessibleAccounts(actor), Optional.empty(), Optional.empty());
    }
    private WalletResponse preview(WalletRequest request, UUID actor) {
        if (request.account().isEmpty() || request.amount() <= 0 || (request.recipient().isPresent()==request.recipientName().isPresent())) return WalletResponse.error(request.requestId(), WalletProtocol.Error.MALFORMED);
        Optional<AccountId> destination=request.recipient().isPresent()?request.recipient():request.recipientName().flatMap(name -> commands.balanceByVerifiedName(name).map(AccountSnapshot::id));
        if(destination.isEmpty()) return new WalletResponse(request.requestId(),WalletProtocol.Response.PREVIEW_RESULT,Optional.empty(),Optional.empty(),List.of(),commands.accessibleAccounts(actor),Optional.empty(),Optional.of(PaymentResult.Status.UNKNOWN_ACCOUNT.name()));
        PaymentResult result = commands.previewPayment(actor, request.account().get(), destination.get(), request.amount());
        if (result.status()==PaymentResult.Status.PREVIEW_READY && result.preview().isPresent() && !result.preview().get().confirmationRequired()) {
            PaymentResult executed=commands.executePreview(actor,result.preview().get());
            return new WalletResponse(request.requestId(), WalletProtocol.Response.TRANSACTION_COMMITTED, commands.accountForActor(actor, request.account().get()), executed.preview(), List.of(), commands.accessibleAccounts(actor), Optional.empty(), Optional.of(executed.status().name()));
        }
        return new WalletResponse(request.requestId(), WalletProtocol.Response.PREVIEW_RESULT, Optional.empty(), result.preview(), List.of(), commands.accessibleAccounts(actor), Optional.empty(), Optional.of(result.status().name()));
    }
    private WalletResponse confirm(WalletRequest request, UUID actor) {
        if (request.confirmationNonce().isEmpty()) return WalletResponse.error(request.requestId(), WalletProtocol.Error.MALFORMED);
        PaymentResult result = commands.confirmPayment(actor, request.confirmationNonce().get());
        return new WalletResponse(request.requestId(), WalletProtocol.Response.TRANSACTION_COMMITTED, result.preview().flatMap(value -> commands.accountForActor(actor, value.source())).or(() -> commands.balance(actor)), result.preview(), List.of(), commands.accessibleAccounts(actor), Optional.empty(), Optional.of(result.status().name()));
    }
    private WalletResponse cancel(WalletRequest request, UUID actor) {
        if (request.confirmationNonce().isEmpty()) return WalletResponse.error(request.requestId(), WalletProtocol.Error.MALFORMED);
        PaymentResult result = commands.cancelPaymentPreview(actor, request.confirmationNonce().get());
        return new WalletResponse(request.requestId(), WalletProtocol.Response.NOTIFICATION, Optional.empty(), result.preview(), List.of(), commands.accessibleAccounts(actor), Optional.empty(), Optional.of(result.status().name()));
    }
    private WalletResponse requestPage(WalletRequest request,UUID actor){
        boolean incoming=request.recipientName().map("in"::equals).orElse(true);
        return requestPage(request.requestId(),actor,incoming,Optional.empty());
    }
    private WalletResponse createRequest(WalletRequest request,UUID actor){
        if(request.recipientName().isEmpty()||request.amount()<=0)return WalletResponse.error(request.requestId(),WalletProtocol.Error.MALFORMED);
        Optional<UUID> payer=commands.balanceByVerifiedName(request.recipientName().get()).map(AccountSnapshot::ownerId);
        if(payer.isEmpty())return requestPage(request.requestId(),actor,false,Optional.of("UNKNOWN_PLAYER"));
        PaymentRequestResult result=commands.createRequest(actor,payer.get(),request.amount(),request.memo().orElse(""));
        return requestPage(request.requestId(),actor,false,Optional.of(result.status().name()));
    }
    private WalletResponse payRequest(WalletRequest request,UUID actor){
        if(request.confirmationNonce().isEmpty()||request.account().isEmpty())return WalletResponse.error(request.requestId(),WalletProtocol.Error.MALFORMED);
        PaymentRequestResult result=commands.payRequest(actor,request.account().get(),request.confirmationNonce().get());
        if(result.status()==PaymentRequestResult.Status.PAYMENT_CONFIRMATION_REQUIRED){
            Optional<com.gogleox.scrip.payment.PaymentPreview> preview=commands.requestConfirmationPreview(actor,request.confirmationNonce().get());
            return new WalletResponse(request.requestId(),WalletProtocol.Response.PREVIEW_RESULT,Optional.empty(),preview,List.of(),commands.accessibleAccounts(actor),Optional.empty(),Optional.of(result.status().name()));
        }
        if(result.status()==PaymentRequestResult.Status.PAID)return new WalletResponse(request.requestId(),WalletProtocol.Response.TRANSACTION_COMMITTED,commands.accountForActor(actor,request.account().get()),Optional.empty(),List.of(),commands.accessibleAccounts(actor),Optional.empty(),Optional.of("EXECUTED"));
        return requestPage(request.requestId(),actor,true,Optional.of(result.status().name()));
    }
    private WalletResponse transitionRequest(WalletRequest request,UUID actor,boolean cancel){
        if(request.confirmationNonce().isEmpty())return WalletResponse.error(request.requestId(),WalletProtocol.Error.MALFORMED);
        PaymentRequestResult result=cancel?commands.cancelRequest(actor,request.confirmationNonce().get()):commands.declineRequest(actor,request.confirmationNonce().get());
        return requestPage(request.requestId(),actor,!cancel,Optional.of(result.status().name()));
    }
    private WalletResponse requestPage(long requestId,UUID actor,boolean incoming,Optional<String> detail){
        List<WalletPaymentRequest> views=(incoming?commands.requestInbox(actor):commands.requestOutbox(actor)).stream().limit(WalletProtocol.MAX_REQUEST_VIEWS).map(request->view(request,incoming)).toList();
        return new WalletResponse(requestId,WalletProtocol.Response.REQUEST_PAGE,Optional.empty(),Optional.empty(),List.of(),commands.accessibleAccounts(actor),Optional.empty(),detail,views);
    }
    private WalletPaymentRequest view(PaymentRequest request,boolean incoming){
        UUID other=incoming?request.requesterId():request.payerId();
        String name=commands.verifiedPlayerName(other).orElse("Unknown");
        return new WalletPaymentRequest(request.id(),name,request.amount(),request.memo(),request.createdAt().toEpochMilli(),request.expiresAt().toEpochMilli(),request.status(),incoming);
    }
}
