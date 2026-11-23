package com.haircutstyle.payment.provider;

public record PaymentProviderResult(
        ProviderOutcome outcome,
        String providerReference,
        String message
) {
}