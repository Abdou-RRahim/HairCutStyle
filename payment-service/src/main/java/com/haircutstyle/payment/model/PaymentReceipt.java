
package com.haircutstyle.payment.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "payment_receipts",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_receipt_number",
            columnNames = "receipt_number"
        ),
        @UniqueConstraint(
            name = "uk_receipt_payment",
            columnNames = "payment_id"
        )
    }
)
public class PaymentReceipt {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "receipt_number", nullable = false, length = 60)
    private String receiptNumber;

    @Column(name = "payment_id", nullable = false, length = 36)
    private String paymentId;

    @Column(name = "reservation_id", nullable = false, length = 100)
    private String reservationId;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    protected PaymentReceipt() {
        // Constructeur exigé par JPA.
    }

    public PaymentReceipt(
            String receiptNumber,
            String paymentId,
            String reservationId,
            BigDecimal amount,
            String currency) {

        this.id = UUID.randomUUID().toString();
        this.receiptNumber = receiptNumber;
        this.paymentId = paymentId;
        this.reservationId = reservationId;
        this.amount = amount;
        this.currency = currency;
        this.issuedAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getReservationId() {
        return reservationId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }
}
