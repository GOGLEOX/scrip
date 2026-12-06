package com.gogleox.scrip.request;

/** Terminal states never return to pending. */
public enum PaymentRequestStatus { PENDING, PAID, DECLINED, CANCELLED, EXPIRED }
