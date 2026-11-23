
package com.haircutstyle.payment.repository;

import com.haircutstyle.payment.model.PaymentReceipt;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentReceiptRepository
        extends JpaRepository<PaymentReceipt, String> {

    Optional<PaymentReceipt> findByPaymentId(
        String paymentId
    );

    Optional<PaymentReceipt> findByReceiptNumber(
        String receiptNumber
    );
}
