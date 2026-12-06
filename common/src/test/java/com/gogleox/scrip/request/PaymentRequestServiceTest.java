package com.gogleox.scrip.request;

import com.gogleox.scrip.account.*;
import com.gogleox.scrip.ledger.AccountLedger;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PaymentRequestServiceTest {
    @TempDir Path directory;
    private static final UUID REQUESTER=UUID.fromString("00000000-0000-0000-0000-000000000101"),PAYER=UUID.fromString("00000000-0000-0000-0000-000000000102");
    @Test void durableRequestPaysOnlyWhenThePayerAuthorizesIt(){
        UUID id;
        try(AccountLedger ledger=AccountLedger.open(directory,CurrencyDefinition.defaultCurrency())){
            AccountId requester=ledger.registerPlayer(REQUESTER,"Requester").toCompletableFuture().join().id();AccountId payer=ledger.registerPlayer(PAYER,"Payer").toCompletableFuture().join().id();ledger.adjust(new AdjustmentRequest(UUID.randomUUID(),payer,50,"seed")).toCompletableFuture().join();
            PaymentRequestService service=new PaymentRequestService(ledger);PaymentRequestResult created=service.create(REQUESTER,PAYER,10,"coffee");assertEquals(PaymentRequestResult.Status.CREATED,created.status());id=created.request().orElseThrow().id();assertEquals(PaymentRequestResult.Status.UNAUTHORIZED,service.pay(REQUESTER,id).status());assertEquals(PaymentRequestResult.Status.PAID,service.pay(PAYER,id).status());assertEquals(10,ledger.findAccount(requester).orElseThrow().balance().units());
        }
        try(AccountLedger ledger=AccountLedger.open(directory,CurrencyDefinition.defaultCurrency())){assertEquals(PaymentRequestStatus.PAID,ledger.paymentRequest(id).orElseThrow().status());}
    }
    @Test void rejectsUnknownPayerAndUnsafeMemo(){try(AccountLedger ledger=AccountLedger.open(directory,CurrencyDefinition.defaultCurrency())){ledger.registerPlayer(REQUESTER,"Requester").toCompletableFuture().join();PaymentRequestService service=new PaymentRequestService(ledger);assertEquals(PaymentRequestResult.Status.INVALID,service.create(REQUESTER,PAYER,1,"ok").status());assertEquals(PaymentRequestResult.Status.INVALID,service.create(REQUESTER,REQUESTER,1,"\n").status());}}
    @Test void largeRequestRequiresAndUsesServerConfirmation(){try(AccountLedger ledger=AccountLedger.open(directory,CurrencyDefinition.defaultCurrency())){AccountId payer=ledger.registerPlayer(PAYER,"Payer").toCompletableFuture().join().id();ledger.registerPlayer(REQUESTER,"Requester").toCompletableFuture().join();ledger.adjust(new AdjustmentRequest(UUID.randomUUID(),payer,2_000,"seed")).toCompletableFuture().join();PaymentRequestService service=new PaymentRequestService(ledger);UUID id=service.create(REQUESTER,PAYER,2_000,"large").request().orElseThrow().id();assertEquals(PaymentRequestResult.Status.PAYMENT_CONFIRMATION_REQUIRED,service.pay(PAYER,id).status());assertEquals(PaymentRequestResult.Status.PAID,service.confirm(PAYER,service.confirmationNonce(PAYER,id).orElseThrow()).status());}}
    @Test void confirmationCannotBeConsumedByAnotherPlayer(){try(AccountLedger ledger=AccountLedger.open(directory,CurrencyDefinition.defaultCurrency())){AccountId payer=ledger.registerPlayer(PAYER,"Payer").toCompletableFuture().join().id();ledger.registerPlayer(REQUESTER,"Requester").toCompletableFuture().join();ledger.adjust(new AdjustmentRequest(UUID.randomUUID(),payer,2_000,"seed")).toCompletableFuture().join();PaymentRequestService service=new PaymentRequestService(ledger);UUID id=service.create(REQUESTER,PAYER,2_000,"large").request().orElseThrow().id();assertEquals(PaymentRequestResult.Status.PAYMENT_CONFIRMATION_REQUIRED,service.pay(PAYER,id).status());UUID nonce=service.confirmationNonce(PAYER,id).orElseThrow();assertEquals(PaymentRequestResult.Status.UNAUTHORIZED,service.confirm(REQUESTER,nonce).status());assertEquals(PaymentRequestResult.Status.PAID,service.confirm(PAYER,nonce).status());}}
    @Test void requestIdentityAndPrivacyPreferenceSurviveCompaction(){UUID id=UUID.fromString("00000000-0000-0000-0000-000000000103");try(AccountLedger ledger=AccountLedger.open(directory,CurrencyDefinition.defaultCurrency())){ledger.registerPlayer(PAYER,"Payer").toCompletableFuture().join();ledger.registerPlayer(REQUESTER,"Requester").toCompletableFuture().join();PaymentRequestService service=new PaymentRequestService(ledger);assertEquals(PaymentRequestResult.Status.CREATED,service.create(id,REQUESTER,PAYER,10,"invoice").status());assertEquals(PaymentRequestResult.Status.FOUND,service.create(id,REQUESTER,PAYER,10,"invoice").status());assertTrue(service.setBlocked(PAYER,REQUESTER,true));assertEquals(PaymentRequestResult.Status.BLOCKED,service.create(REQUESTER,PAYER,10,"next").status());assertTrue(ledger.compactJournal().toCompletableFuture().join()>0);}try(AccountLedger ledger=AccountLedger.open(directory,CurrencyDefinition.defaultCurrency())){assertEquals(PaymentRequestStatus.PENDING,ledger.paymentRequest(id).orElseThrow().status());assertTrue(ledger.isPaymentRequestBlocked(PAYER,REQUESTER));}}
}
