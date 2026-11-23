package com.haircutstyle.payment.provider;

import com.haircutstyle.payment.model.Payment;

public interface PaymentProvider {

    PaymentProviderResult process(Payment payment);
}