
package com.haircutstyle.payment.service;

import com.haircutstyle.payment.model.InPersonFallbackReason;
import com.haircutstyle.payment.model.PaymentMethod;

import java.math.BigDecimal;

public record InitiatePaymentCommand(
        String reservationId,
        String idempotencyKey,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        String approvedBy,
        String approvalReference,
        String previousPaymentId,
        InPersonFallbackReason fallbackReason
) {
}
