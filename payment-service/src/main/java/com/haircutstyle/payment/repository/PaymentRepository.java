
package com.haircutstyle.payment.repository;

import com.haircutstyle.payment.model.Payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository
        extends JpaRepository<Payment, String> {

    // Retrouver un paiement grâce à sa clé d'idempotence.
    Optional<Payment> findByIdempotencyKey(
        String idempotencyKey
    );

    // Vérifier qu'une tentative précédente appartient
    // bien à la réservation concernée.
    Optional<Payment> findByIdAndReservationId(
        String paymentId,
        String reservationId
    );

    // Consulter l'historique des paiements d'une réservation.
    List<Payment> findAllByReservationIdOrderByCreatedAtDesc(
        String reservationId
    );
}
