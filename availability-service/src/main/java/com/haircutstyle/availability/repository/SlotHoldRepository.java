package com.haircutstyle.availability.repository;

import com.haircutstyle.availability.model.HoldStatus;
import com.haircutstyle.availability.model.SlotHold;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SlotHoldRepository
        extends JpaRepository<SlotHold, String> {

    Optional<SlotHold> findByIdAndReservationId(
        String id,
        String reservationId
    );

    Optional<SlotHold>
    findFirstByReservationIdAndStatusInOrderByCreatedAtDesc(
        String reservationId,
        Collection<HoldStatus> statuses
    );

    @Query("""
        SELECT h FROM SlotHold h
        WHERE h.stylistId = :stylistId
          AND h.startTime < :endTime
          AND h.endTime > :startTime
          AND (
              h.status = :confirmed
              OR (
                  h.status = :held
                  AND h.expiresAt > :now
              )
          )
        """)
    List<SlotHold> findOverlappingActiveHolds(
        @Param("stylistId") String stylistId,
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime,
        @Param("now") LocalDateTime now,
        @Param("held") HoldStatus held,
        @Param("confirmed") HoldStatus confirmed
    );
}
