package com.haircutstyle.reservation.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "reservations",
    indexes = {
        @Index(
            name = "idx_reservation_customer",
            columnList = "customer_id"
        ),
        @Index(
            name = "idx_reservation_stylist_start",
            columnList = "stylist_id, start_time"
        )
    },
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_reservation_idempotency_key",
            columnNames = "idempotency_key"
        )
    }
)
public class Reservation {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(name = "service_id", nullable = false)
    private Long serviceId;

    @Column(name = "stylist_id", nullable = false, length = 100)
    private String stylistId;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ReservationStatus status;

    @Column(name = "hold_id", length = 36)
    private String holdId;

    @Column(name = "payment_id", length = 36)
    private String paymentId;

    @Column(name = "idempotency_key", nullable = false, length = 150)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private long version;

    protected Reservation() {
        // Constructeur requis par JPA.
    }
public Reservation(
        String reservationId,
        String customerId,
        Long serviceId,
        String stylistId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        BigDecimal amount,
        String currency,
        String idempotencyKey) {

    this.id = reservationId;
    this.customerId = customerId;
    this.serviceId = serviceId;
    this.stylistId = stylistId;
    this.startTime = startTime;
    this.endTime = endTime;
    this.amount = amount;
    this.currency = currency;
    this.idempotencyKey = idempotencyKey;
    this.status = ReservationStatus.PENDING_PAYMENT;
    this.createdAt = LocalDateTime.now();
    this.updatedAt = this.createdAt;
}

    public void attachHold(String holdId) {
        this.holdId = holdId;
        touch();
    }

    public void markConfirmed(String paymentId) {
        this.paymentId = paymentId;
        this.status = ReservationStatus.CONFIRMED;
        touch();
    }

    public void markPaymentFailed(String paymentId) {
    this.paymentId = paymentId;
    this.status = ReservationStatus.PAYMENT_FAILED;
    touch();
    }

    public void markPaymentFailed() {
        markPaymentFailed(this.paymentId);
    }

    public void markPaymentUnknown(String paymentId) {
        this.paymentId = paymentId;
        this.status = ReservationStatus.PAYMENT_UNKNOWN;
        touch();
    }

    public void cancel() {
        if (this.status != ReservationStatus.CONFIRMED) {
            throw new IllegalStateException(
                "Seule une réservation confirmée peut être annulée."
            );
        }

        this.status = ReservationStatus.CANCELLED;
        touch();
    }

    private void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public String getStylistId() {
        return stylistId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public String getHoldId() {
        return holdId;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}