package com.gogleox.scrip.request;

import java.util.Optional;

public record PaymentRequestResult(Status status, Optional<PaymentRequest> request) { public enum Status { CREATED, FOUND, PAID, DECLINED, CANCELLED, EXPIRED, NOT_FOUND, UNAUTHORIZED, INVALID, CONFLICT, LIMIT_REACHED, BLOCKED, PAYMENT_CONFIRMATION_REQUIRED, PAYMENT_FAILED } public PaymentRequestResult { request=request==null?Optional.empty():request; } public static PaymentRequestResult of(Status status,PaymentRequest request){return new PaymentRequestResult(status,Optional.ofNullable(request));} }
