
package com.haircutstyle.availability.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "slot_holds",
    indexes = {
        @Index(
            name = "idx_hold_stylist_start",
            columnList = "stylist_id, start_time"
        )
    }
)
public class SlotHold {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "stylist_id", nullable = false, length = 100)
    private String stylistId;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "reservation_id", nullable = false, length = 100)
    private String reservationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HoldStatus status;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected SlotHold() {
    }

    public SlotHold(
            String stylistId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String reservationId) {

        this.id = UUID.randomUUID().toString();
        this.stylistId = stylistId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reservationId = reservationId;
        this.status = HoldStatus.HELD;
        this.createdAt = LocalDateTime.now();
        this.expiresAt = this.createdAt.plusMinutes(10);
    }

    public String getId() {
        return id;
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

    public String getReservationId() {
        return reservationId;
    }

    public HoldStatus getStatus() {
        return status;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void confirm() {
        this.status = HoldStatus.CONFIRMED;
        this.expiresAt = null;
    }

    public void release() {
        this.status = HoldStatus.RELEASED;
        this.expiresAt = null;
    }

    public void expire() {
        this.status = HoldStatus.EXPIRED;
        this.expiresAt = null;
    }
}
