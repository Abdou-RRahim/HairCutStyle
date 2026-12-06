
package com.haircutstyle.availability.service;

import com.haircutstyle.availability.exception.HoldNotFoundException;
import com.haircutstyle.availability.exception.SlotExpiredException;
import com.haircutstyle.availability.exception.SlotUnavailableException;

import com.haircutstyle.availability.model.AvailabilityMutex;
import com.haircutstyle.availability.model.HoldStatus;
import com.haircutstyle.availability.model.SlotHold;

import com.haircutstyle.availability.repository.AvailabilityMutexRepository;
import com.haircutstyle.availability.repository.SlotHoldRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

@Service
public class AvailabilityManager {

    private static final String GLOBAL_LOCK_ID = "GLOBAL";

    private static final int MAX_DURATION_MINUTES = 480;

    private final SlotHoldRepository holdRepository;
    private final AvailabilityMutexRepository mutexRepository;

    private final LocalTime openingTime;
    private final LocalTime closingTime;
    private final int slotStepMinutes;

    public AvailabilityManager(
            SlotHoldRepository holdRepository,
            AvailabilityMutexRepository mutexRepository,
            @Value("${haircutstyle.availability.opening-time:09:00}")
            LocalTime openingTime,
            @Value("${haircutstyle.availability.closing-time:18:00}")
            LocalTime closingTime,
            @Value("${haircutstyle.availability.slot-step-minutes:15}")
            int slotStepMinutes) {

        this.holdRepository = holdRepository;
        this.mutexRepository = mutexRepository;
        this.openingTime = openingTime;
        this.closingTime = closingTime;
        this.slotStepMinutes = slotStepMinutes;

        if (!openingTime.isBefore(closingTime)) {
            throw new IllegalArgumentException(
                "L'heure d'ouverture doit précéder l'heure de fermeture."
            );
        }

        if (slotStepMinutes <= 0) {
            throw new IllegalArgumentException(
                "Le pas des créneaux doit être positif."
            );
        }
    }

    // --------------------------------------------------
    // Vérification de disponibilité
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public boolean isAvailable(
            String stylistId,
            LocalDateTime startTime,
            int durationMinutes) {

        validateRequest(stylistId, startTime, durationMinutes);

        return isAvailableAt(
            stylistId,
            startTime,
            durationMinutes
        );
    }

    private boolean isAvailableAt(
            String stylistId,
            LocalDateTime startTime,
            int durationMinutes) {

        LocalDateTime endTime =
            startTime.plusMinutes(durationMinutes);

        if (!isWithinBusinessHours(startTime, endTime)) {
            return false;
        }

        return holdRepository.findOverlappingActiveHolds(
            stylistId,
            startTime,
            endTime,
            LocalDateTime.now(),
            HoldStatus.HELD,
            HoldStatus.CONFIRMED
        ).isEmpty();
    }

    // --------------------------------------------------
    // Recherche de plusieurs créneaux disponibles
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public List<LocalDateTime> findAvailableSlots(
            String stylistId,
            LocalDate date,
            int durationMinutes) {

        validateDuration(durationMinutes);

        if (stylistId == null || stylistId.isBlank()) {
            throw new IllegalArgumentException(
                "L'identifiant du coiffeur est obligatoire."
            );
        }

        List<LocalDateTime> availableSlots = new ArrayList<>();

        LocalDateTime candidate =
            LocalDateTime.of(date, openingTime);

        LocalDateTime lastPossibleStart =
            LocalDateTime.of(date, closingTime)
                .minusMinutes(durationMinutes);
        LocalDateTime now = LocalDateTime.now();

        while (!candidate.isAfter(lastPossibleStart)) {

            if (candidate.isAfter(now) && isAvailableAt(
                    stylistId,
                    candidate,
                    durationMinutes)) {

                availableSlots.add(candidate);
            }

            candidate = candidate.plusMinutes(slotStepMinutes);
        }

        return availableSlots;
    }

    // --------------------------------------------------
    // Blocage temporaire d'un créneau
    // --------------------------------------------------

    @Transactional
    public SlotHold holdSlot(
            String stylistId,
            LocalDateTime startTime,
            int durationMinutes,
            String reservationId) {

        validateRequest(stylistId, startTime, durationMinutes);

        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException(
                "L'identifiant de réservation est obligatoire."
            );
        }

        acquireGlobalLock();

        LocalDateTime now = LocalDateTime.now();

        // Idempotence : une même réservation ne doit pas
        // créer plusieurs blocages actifs.
        var existing = holdRepository
            .findFirstByReservationIdAndStatusInOrderByCreatedAtDesc(
                reservationId,
                EnumSet.of(HoldStatus.HELD, HoldStatus.CONFIRMED)
            );

        if (existing.isPresent()) {

            SlotHold previous = existing.get();

            if (previous.getStatus() == HoldStatus.HELD
                    && !previous.getExpiresAt().isAfter(now)) {

                previous.expire();
                holdRepository.saveAndFlush(previous);

            } else if (
                    previous.getStylistId().equals(stylistId)
                    && previous.getStartTime().equals(startTime)
                    && previous.getEndTime().equals(
                        startTime.plusMinutes(durationMinutes)
                    )) {

                return previous;

            } else {

                throw new SlotUnavailableException(
                    "Cette réservation possède déjà un créneau actif."
                );
            }
        }

        LocalDateTime endTime =
            startTime.plusMinutes(durationMinutes);

        if (!isWithinBusinessHours(startTime, endTime)) {
            throw new SlotUnavailableException(
                "Le créneau demandé est en dehors des heures d'ouverture."
            );
        }

        if (!holdRepository.findOverlappingActiveHolds(
                stylistId,
                startTime,
                endTime,
                now,
                HoldStatus.HELD,
                HoldStatus.CONFIRMED
        ).isEmpty()) {

            throw new SlotUnavailableException(
                "Ce créneau est déjà réservé ou temporairement bloqué."
            );
        }

        SlotHold hold = new SlotHold(
            stylistId,
            startTime,
            endTime,
            reservationId
        );

        return holdRepository.save(hold);
    }

    // --------------------------------------------------
    // Confirmation d'un blocage
    // --------------------------------------------------

    @Transactional(noRollbackFor = SlotExpiredException.class)
    public SlotHold confirmHold(
            String holdId,
            String reservationId) {

        acquireGlobalLock();

        SlotHold hold = findHold(holdId, reservationId);

        if (hold.getStatus() == HoldStatus.CONFIRMED) {
            return hold;
        }

        if (hold.getStatus() != HoldStatus.HELD) {
            throw new IllegalStateException(
                "Ce blocage ne peut plus être confirmé."
            );
        }

        if (hold.getExpiresAt() == null
                || !hold.getExpiresAt().isAfter(LocalDateTime.now())) {

            hold.expire();
            holdRepository.saveAndFlush(hold);

            throw new SlotExpiredException(
                "Le délai de réservation temporaire est dépassé."
            );
        }

        hold.confirm();

        return holdRepository.save(hold);
    }

    // --------------------------------------------------
    // Libération d'un créneau
    // --------------------------------------------------

    @Transactional
    public SlotHold releaseHold(
            String holdId,
            String reservationId) {

        acquireGlobalLock();

        SlotHold hold = findHold(holdId, reservationId);

        if (hold.getStatus() == HoldStatus.RELEASED
                || hold.getStatus() == HoldStatus.EXPIRED) {
            return hold;
        }

        if (hold.getStatus() == HoldStatus.HELD
                && !hold.getExpiresAt().isAfter(LocalDateTime.now())) {

            hold.expire();

        } else {

            hold.release();
        }

        return holdRepository.save(hold);
    }

    // --------------------------------------------------
    // Méthodes utilitaires
    // --------------------------------------------------

    private void acquireGlobalLock() {

        AvailabilityMutex mutex = mutexRepository
            .lockById(GLOBAL_LOCK_ID)
            .orElseThrow(() -> new IllegalStateException(
                "Le verrou global n'a pas été initialisé."
            ));
    }

    private SlotHold findHold(
            String holdId,
            String reservationId) {

        return holdRepository
            .findByIdAndReservationId(holdId, reservationId)
            .orElseThrow(() -> new HoldNotFoundException(
                "Blocage introuvable pour cette réservation."
            ));
    }

    private void validateRequest(
            String stylistId,
            LocalDateTime startTime,
            int durationMinutes) {

        if (stylistId == null || stylistId.isBlank()) {
            throw new IllegalArgumentException(
                "L'identifiant du coiffeur est obligatoire."
            );
        }

        if (startTime == null || !startTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                "Le créneau doit se situer dans le futur."
            );
        }

        validateDuration(durationMinutes);
    }

    private void validateDuration(int durationMinutes) {

        if (durationMinutes <= 0
                || durationMinutes > MAX_DURATION_MINUTES) {

            throw new IllegalArgumentException(
                "La durée doit être comprise entre 1 et 480 minutes."
            );
        }
    }

    private boolean isWithinBusinessHours(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        return !startTime.toLocalTime().isBefore(openingTime)
            && !endTime.toLocalTime().isAfter(closingTime)
            && startTime.toLocalDate().equals(endTime.toLocalDate());
    }
}
