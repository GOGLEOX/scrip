package com.gogleox.scrip.request;

import com.gogleox.scrip.account.AccountId;
import com.gogleox.scrip.ledger.AccountLedger;
import com.gogleox.scrip.payment.PaymentPreview;
import com.gogleox.scrip.payment.PaymentResult;
import com.gogleox.scrip.payment.PaymentService;
import java.time.Clock;
import java.time.Duration;
import java.util.*;

/** Server-owned request coordinator. Requests only enter PAID after the normal payment service commits. */
public final class PaymentRequestService {
    private static final Duration LIFETIME=Duration.ofDays(7);
    private final AccountLedger ledger;private final PaymentService payments;private final Clock clock;private final Map<UUID,Pending> pending=new HashMap<>();
    public PaymentRequestService(AccountLedger ledger){this(ledger,new PaymentService(ledger),Clock.systemUTC());}
    PaymentRequestService(AccountLedger ledger,PaymentService payments,Clock clock){this.ledger=Objects.requireNonNull(ledger);this.payments=Objects.requireNonNull(payments);this.clock=Objects.requireNonNull(clock);}
    public PaymentRequestResult create(UUID requester,UUID payer,long amount,String memo){return create(UUID.randomUUID(),requester,payer,amount,memo);}
    /** A trusted server caller may supply a stable ID to make a retried create idempotent. */
    public PaymentRequestResult create(UUID requestId,UUID requester,UUID payer,long amount,String memo){if(requestId==null||memo==null||memo.length()>120||!memo.chars().allMatch(value->value>=32&&value<127))return PaymentRequestResult.of(PaymentRequestResult.Status.INVALID,null);Optional<com.gogleox.scrip.account.AccountSnapshot> account=ledger.findPersonal(requester);if(account.isEmpty()||ledger.findPersonal(payer).isEmpty()||amount<=0)return PaymentRequestResult.of(PaymentRequestResult.Status.INVALID,null);PaymentRequest existing=ledger.paymentRequest(requestId).orElse(null);if(existing!=null)return existing.requesterId().equals(requester)&&existing.payerId().equals(payer)&&existing.payeeAccount().equals(account.orElseThrow().id())&&existing.amount()==amount&&existing.memo().equals(memo)?PaymentRequestResult.of(PaymentRequestResult.Status.FOUND,existing):PaymentRequestResult.of(PaymentRequestResult.Status.CONFLICT,existing);PaymentRequest request=new PaymentRequest(requestId,requester,payer,account.get().id(),amount,memo,clock.instant(),clock.instant().plus(LIFETIME),PaymentRequestStatus.PENDING);return ledger.createPaymentRequest(request).toCompletableFuture().join();}
    public boolean setBlocked(UUID payer,UUID requester,boolean blocked){return ledger.setPaymentRequestBlocked(UUID.randomUUID(),payer,requester,blocked).toCompletableFuture().join();}
    public PaymentRequestResult pay(UUID payer,UUID id){return ledger.findPersonal(payer).map(account->pay(payer,account.id(),id)).orElseGet(()->PaymentRequestResult.of(PaymentRequestResult.Status.PAYMENT_FAILED,null));}
    /** Source selection is validated by the existing payment preview service. */
    public PaymentRequestResult pay(UUID payer,AccountId source,UUID id){PaymentRequest request=ledger.paymentRequest(id).orElse(null);if(request==null)return PaymentRequestResult.of(PaymentRequestResult.Status.NOT_FOUND,null);if(!request.payerId().equals(payer))return PaymentRequestResult.of(PaymentRequestResult.Status.UNAUTHORIZED,request);if(!clock.instant().isBefore(request.expiresAt()))return ledger.transitionPaymentRequest(UUID.randomUUID(),payer,id,PaymentRequestStatus.EXPIRED).toCompletableFuture().join();PaymentResult result=payments.preview(payer,source,request.payeeAccount(),request.amount());if(result.status()!=PaymentResult.Status.PREVIEW_READY)return PaymentRequestResult.of(PaymentRequestResult.Status.PAYMENT_FAILED,request);PaymentPreview preview=result.preview().orElseThrow();pending.put(preview.nonce(),new Pending(id,preview));if(preview.confirmationRequired())return PaymentRequestResult.of(PaymentRequestResult.Status.PAYMENT_CONFIRMATION_REQUIRED,request);return settle(payer,preview.nonce());}
    public PaymentRequestResult confirm(UUID payer,UUID nonce){return settle(payer,nonce);}
    public Optional<UUID> confirmationNonce(UUID payer,UUID requestId){return pending.entrySet().stream().filter(entry->entry.getValue().requestId().equals(requestId)).map(Map.Entry::getKey).filter(nonce->ledger.paymentRequest(requestId).map(request->request.payerId().equals(payer)).orElse(false)).findFirst();}
    public Optional<PaymentPreview> confirmationPreview(UUID payer,UUID requestId){return confirmationNonce(payer,requestId).flatMap(nonce->Optional.ofNullable(pending.get(nonce)).map(Pending::preview));}
    private PaymentRequestResult settle(UUID payer,UUID nonce){Pending pendingPayment=pending.get(nonce);if(pendingPayment==null)return PaymentRequestResult.of(PaymentRequestResult.Status.NOT_FOUND,null);UUID id=pendingPayment.requestId();PaymentRequest request=ledger.paymentRequest(id).orElse(null);if(request==null||!request.payerId().equals(payer))return PaymentRequestResult.of(PaymentRequestResult.Status.UNAUTHORIZED,request);pending.remove(nonce);PaymentResult result=payments.confirm(payer,nonce);if(result.status()!=PaymentResult.Status.EXECUTED)return PaymentRequestResult.of(PaymentRequestResult.Status.PAYMENT_FAILED,request);return ledger.transitionPaymentRequest(UUID.randomUUID(),payer,id,PaymentRequestStatus.PAID).toCompletableFuture().join();}
    private record Pending(UUID requestId,PaymentPreview preview) { }
}
