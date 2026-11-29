package com.haircutstyle.reservation.repository;

import com.haircutstyle.reservation.model.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository
        extends JpaRepository<Reservation, String> {

    Optional<Reservation> findByIdempotencyKey(String idempotencyKey);

    List<Reservation> findByCustomerIdOrderByCreatedAtDesc(
            String customerId
    );

    boolean existsByIdempotencyKey(String idempotencyKey);
}