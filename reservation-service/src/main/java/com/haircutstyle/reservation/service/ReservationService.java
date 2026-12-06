package com.haircutstyle.reservation.service;

import com.haircutstyle.availability.grpc.SlotOperationResponse;
import com.haircutstyle.reservation.client.AvailabilityClient;
import com.haircutstyle.reservation.client.AvailabilityIntegrationException;
import com.haircutstyle.reservation.client.CatalogClient;
import com.haircutstyle.reservation.client.CatalogServiceResponse;
import com.haircutstyle.reservation.client.PaymentIntegrationException;
import com.haircutstyle.reservation.client.PaymentSoapClient;
import com.haircutstyle.reservation.client.soap.contract.InitiatePaymentResponse;
import com.haircutstyle.reservation.dto.CreateReservationRequest;
import com.haircutstyle.reservation.dto.AvailableSlotResponse;
import com.haircutstyle.reservation.dto.ReservationResponse;
import com.haircutstyle.reservation.exception.IdempotencyConflictException;
import com.haircutstyle.reservation.exception.ReservationNotFoundException;
import com.haircutstyle.reservation.model.Reservation;
import com.haircutstyle.reservation.model.ReservationStatus;
import com.haircutstyle.reservation.repository.ReservationRepository;
import io.grpc.Status;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final CatalogClient catalogClient;
    private final AvailabilityClient availabilityClient;
    private final PaymentSoapClient paymentSoapClient;

    public ReservationService(
            ReservationRepository reservationRepository,
            CatalogClient catalogClient,
            AvailabilityClient availabilityClient,
            PaymentSoapClient paymentSoapClient) {
        this.reservationRepository = reservationRepository;
        this.catalogClient = catalogClient;
        this.availabilityClient = availabilityClient;
        this.paymentSoapClient = paymentSoapClient;
    }

    @Transactional(readOnly = true)
    public ReservationResponse getById(String reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(
                        "Réservation introuvable : " + reservationId
                ));

        return toResponse(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getByCustomerId(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException(
                    "L'identifiant du client est obligatoire."
            );
        }

        return reservationRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AvailableSlotResponse> getAvailableSlots(
            Long serviceId,
            String stylistId,
            LocalDate date) {

        if (serviceId == null || serviceId <= 0) {
            throw new IllegalArgumentException(
                    "L'identifiant de la prestation doit être positif."
            );
        }

        if (stylistId == null || stylistId.isBlank()) {
            throw new IllegalArgumentException(
                    "L'identifiant du coiffeur est obligatoire."
            );
        }

        if (stylistId.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "L'identifiant du coiffeur ne doit pas dépasser 100 caractères."
            );
        }

        if (date == null) {
            throw new IllegalArgumentException(
                    "La date de réservation est obligatoire."
            );
        }

        CatalogServiceResponse offering = catalogClient.getService(serviceId);
        validateOffering(offering);

        return availabilityClient.getAvailableSlots(
                        stylistId.trim(),
                        date,
                        offering.durationMinutes()
                )
                .stream()
                .map(slot -> new AvailableSlotResponse(
                        slot.getStylistId(),
                        LocalDateTime.parse(slot.getStartTime()),
                        LocalDateTime.parse(slot.getEndTime())
                ))
                .toList();
    }

    public ReservationResponse create(
            CreateReservationRequest request,
            String idempotencyKey) {

        String key = normalizeIdempotencyKey(idempotencyKey);

        var existing = reservationRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            Reservation reservation = existing.get();

            if (!matchesRequest(reservation, request)) {
                throw new IdempotencyConflictException(
                        "Cette clé d'idempotence a déjà été utilisée "
                                + "pour une autre demande."
                );
            }

            if (reservation.getStatus() == ReservationStatus.PENDING_PAYMENT) {
                return continueReservation(reservation);
            }

            return toResponse(reservation);
        }

        CatalogServiceResponse offering =
                catalogClient.getService(request.serviceId());

        validateOffering(offering);

        LocalDateTime endTime = request.startTime()
                .plusMinutes(offering.durationMinutes());

        String reservationId = UUID.randomUUID().toString();

        Reservation reservation = new Reservation(
                reservationId,
                request.customerId().trim(),
                request.serviceId(),
                request.stylistId().trim(),
                request.startTime(),
                endTime,
                offering.price(),
                offering.currency(),
                key
        );

        try {
            reservation = reservationRepository.saveAndFlush(reservation);
        } catch (DataIntegrityViolationException exception) {
            Reservation concurrentRequest =
                    reservationRepository.findByIdempotencyKey(key)
                            .orElseThrow(() -> exception);

            if (!matchesRequest(concurrentRequest, request)) {
                throw new IdempotencyConflictException(
                        "Cette clé d'idempotence a déjà été utilisée "
                                + "pour une autre demande."
                );
            }

            if (concurrentRequest.getStatus()
                    == ReservationStatus.PENDING_PAYMENT) {
                return continueReservation(concurrentRequest);
            }

            return toResponse(concurrentRequest);
        }

        return continueReservation(reservation);
    }

    private ReservationResponse continueReservation(
            Reservation reservation) {

        if (reservation.getStatus() != ReservationStatus.PENDING_PAYMENT) {
            return toResponse(reservation);
        }

        if (reservation.getHoldId() == null) {
            int durationMinutes = Math.toIntExact(
                    Duration.between(
                            reservation.getStartTime(),
                            reservation.getEndTime()
                    ).toMinutes()
            );

            try {
                SlotOperationResponse hold =
                        availabilityClient.holdSlot(
                                reservation.getStylistId(),
                                reservation.getStartTime(),
                                durationMinutes,
                                reservation.getId()
                        );

                if (!hold.getSuccess() || hold.getHoldId().isBlank()) {
                    throw new IllegalStateException(
                            "Availability n'a pas confirmé le blocage."
                    );
                }

                reservation.attachHold(hold.getHoldId());
                reservation = reservationRepository.saveAndFlush(reservation);

            } catch (AvailabilityIntegrationException exception) {
                if (isDefinitiveAvailabilityFailure(exception)) {
                    reservationRepository.deleteById(reservation.getId());
                }
                throw exception;
            }
        }

        final InitiatePaymentResponse paymentResponse;

        try {
            paymentResponse = paymentSoapClient.initiateOnlinePayment(
                    reservation.getId(),
                    reservation.getIdempotencyKey(),
                    reservation.getAmount()
            );
        } catch (PaymentIntegrationException exception) {
            reservation.markPaymentUnknown(null);
            reservation = reservationRepository.saveAndFlush(reservation);
            return toResponse(reservation);
        }

        String paymentStatus = paymentResponse.getStatus().value();
        String paymentId = paymentResponse.getPaymentId();

        switch (paymentStatus) {
            case "SUCCEEDED" -> {
                try {
                    SlotOperationResponse confirmation =
                            availabilityClient.confirmHold(
                                    reservation.getHoldId(),
                                    reservation.getId()
                            );

                    if (confirmation.getSuccess()) {
                        reservation.markConfirmed(paymentId);
                    } else {
                        reservation.markPaymentUnknown(paymentId);
                    }
                } catch (AvailabilityIntegrationException exception) {
                    reservation.markPaymentUnknown(paymentId);
                }
            }
            case "FAILED" -> {
                availabilityClient.releaseHold(
                        reservation.getHoldId(),
                        reservation.getId(),
                        "Paiement échoué"
                );
                reservation.markPaymentFailed( paymentId );
            }
            default -> reservation.markPaymentUnknown(paymentId);
        }

        reservation = reservationRepository.saveAndFlush(reservation);
        return toResponse(reservation);
    }

    private boolean isDefinitiveAvailabilityFailure(
            AvailabilityIntegrationException exception) {
        Status.Code code = exception.getGrpcCode();

        return code == Status.Code.ALREADY_EXISTS
                || code == Status.Code.INVALID_ARGUMENT
                || code == Status.Code.FAILED_PRECONDITION;
    }

    private String normalizeIdempotencyKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException(
                    "L'en-tête Idempotency-Key est obligatoire."
            );
        }

        String normalized = key.trim();
        if (normalized.length() > 150) {
            throw new IllegalArgumentException(
                    "Idempotency-Key ne doit pas dépasser 150 caractères."
            );
        }

        return normalized;
    }

    private boolean matchesRequest(
            Reservation reservation,
            CreateReservationRequest request) {
        return reservation.getCustomerId().equals(request.customerId().trim())
                && reservation.getServiceId().equals(request.serviceId())
                && reservation.getStylistId().equals(request.stylistId().trim())
                && reservation.getStartTime().equals(request.startTime());
    }

    private void validateOffering(CatalogServiceResponse offering) {
        if (!offering.active()) {
            throw new IllegalArgumentException(
                    "La prestation demandée n'est pas active."
            );
        }

        if (offering.price() == null
                || offering.price().signum() <= 0
                || offering.durationMinutes() == null
                || offering.durationMinutes() <= 0
                || offering.durationMinutes() > 480) {
            throw new IllegalStateException(
                    "Catalog a renvoyé un prix ou une durée invalide."
            );
        }

        if (!"TND".equals(offering.currency())) {
            throw new IllegalArgumentException(
                    "Payment accepte actuellement uniquement la devise TND."
            );
        }
    }

    private ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getCustomerId(),
                reservation.getServiceId(),
                reservation.getStylistId(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getAmount(),
                reservation.getCurrency(),
                reservation.getStatus(),
                reservation.getHoldId(),
                reservation.getPaymentId(),
                reservation.getCreatedAt(),
                reservation.getUpdatedAt()
        );
    }
}
