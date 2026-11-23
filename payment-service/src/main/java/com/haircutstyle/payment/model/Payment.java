
package com.haircutstyle.payment.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "payments",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_payment_idempotency_key",
            columnNames = "idempotency_key"
        )
    },
    indexes = {
        @Index(
            name = "idx_payment_reservation",
            columnList = "reservation_id"
        )
    }
)
public class Payment {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "reservation_id", nullable = false, length = 100)
    private String reservationId;

    @Column(name = "idempotency_key", nullable = false, length = 150)
    private String idempotencyKey;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(name = "approved_by", length = 100)
    private String approvedBy;

    @Column(name = "approval_reference", length = 150)
    private String approvalReference;

    @Column(name = "previous_payment_id", length = 36)
    private String previousPaymentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "fallback_reason", length = 40)
    private InPersonFallbackReason fallbackReason;

    @Column(name = "provider_reference", length = 150)
    private String providerReference;

    @Column(name = "provider_message", length = 500)
    private String providerMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    protected Payment() {
        // Constructeur exigé par JPA.
    }

    public Payment(
            String reservationId,
            String idempotencyKey,
            BigDecimal amount,
            String currency,
            PaymentMethod paymentMethod,
            String approvedBy,
            String approvalReference,
            String previousPaymentId,
            InPersonFallbackReason fallbackReason) {

        this.id = UUID.randomUUID().toString();

        this.reservationId = reservationId;
        this.idempotencyKey = idempotencyKey;
        this.amount = amount;
        this.currency = currency;

        this.paymentMethod = paymentMethod;
        this.status = PaymentStatus.PENDING;

        this.approvedBy = approvedBy;
        this.approvalReference = approvalReference;
        this.previousPaymentId = previousPaymentId;
        this.fallbackReason = fallbackReason;

        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    // Transitions métier du paiement

    public void markSucceeded(String providerReference) {
        this.status = PaymentStatus.SUCCEEDED;
        this.providerReference = providerReference;
        this.providerMessage = "Paiement accepté.";
        this.updatedAt = LocalDateTime.now();
    }

    public void markInPersonSucceeded(String approvalReference) {

        this.status = PaymentStatus.SUCCEEDED;
        this.providerReference = "INPERSON-" + approvalReference;
        this.providerMessage =
                "Paiement en personne enregistré après validation.";

        this.updatedAt = LocalDateTime.now();
    }

    public void markFailed(String message) {
        this.status = PaymentStatus.FAILED;
        this.providerMessage = message;
        this.updatedAt = LocalDateTime.now();
    }

    public void markUnknown(String message) {
        this.status = PaymentStatus.UNKNOWN;
        this.providerMessage = message;
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void updateTimestamp() {
        this.updatedAt = LocalDateTime.now();
    }

    // Getters

    public String getId() {
        return id;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getApprovedBy() {
        return approvedBy;
    }

    public String getApprovalReference() {
        return approvalReference;
    }

    public String getPreviousPaymentId() {
        return previousPaymentId;
    }

    public InPersonFallbackReason getFallbackReason() {
        return fallbackReason;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public String getProviderMessage() {
        return providerMessage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
