
package com.haircutstyle.availability.service;

import com.haircutstyle.availability.exception.HoldNotFoundException;
import com.haircutstyle.availability.exception.SlotExpiredException;
import com.haircutstyle.availability.exception.SlotUnavailableException;

import com.haircutstyle.availability.grpc.*;

import com.haircutstyle.availability.model.SlotHold;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;

import org.springframework.grpc.server.service.GrpcService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GrpcService
public class AvailabilityGrpcService
        extends AvailabilityServiceGrpc.AvailabilityServiceImplBase {

    private static final Logger log =
        LoggerFactory.getLogger(AvailabilityGrpcService.class);

    private final AvailabilityManager availabilityManager;

    public AvailabilityGrpcService(
            AvailabilityManager availabilityManager) {

        this.availabilityManager = availabilityManager;
    }

    // --------------------------------------------------
    // 1. Vérifier un créneau : Unary RPC
    // --------------------------------------------------

    @Override
    public void checkAvailability(
            CheckAvailabilityRequest request,
            StreamObserver<CheckAvailabilityResponse> responseObserver) {

                    log.info(
                "REQUETE RECUE : stylistId='{}', startTime='{}', durationMinutes={}",
                request.getStylistId(),
                request.getStartTime(),
                request.getDurationMinutes()
            );

        try {
            LocalDateTime startTime =
                LocalDateTime.parse(request.getStartTime());

            boolean available =
                availabilityManager.isAvailable(
                    request.getStylistId(),
                    startTime,
                    request.getDurationMinutes()
                );

            CheckAvailabilityResponse response =
                CheckAvailabilityResponse.newBuilder()
                    .setAvailable(available)
                    .setMessage(
                        available
                            ? "Le créneau est disponible."
                            : "Le créneau n'est pas disponible."
                    )
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception exception) {
            responseObserver.onError(toGrpcError(exception));
        }
    }

    // --------------------------------------------------
    // 2. Diffuser des créneaux : Server Streaming RPC
    // --------------------------------------------------

    @Override
    public void streamAvailableSlots(
            StreamAvailableSlotsRequest request,
            StreamObserver<AvailableSlot> responseObserver) {

        try {
            LocalDate date = LocalDate.parse(request.getDate());

            var slots = availabilityManager.findAvailableSlots(
                request.getStylistId(),
                date,
                request.getDurationMinutes()
            );

            for (LocalDateTime startTime : slots) {

                LocalDateTime endTime = startTime.plusMinutes(
                    request.getDurationMinutes()
                );

                AvailableSlot slot = AvailableSlot.newBuilder()
                    .setStylistId(request.getStylistId())
                    .setStartTime(startTime.toString())
                    .setEndTime(endTime.toString())
                    .build();

                responseObserver.onNext(slot);
            }

            responseObserver.onCompleted();

        } catch (Exception exception) {
            responseObserver.onError(toGrpcError(exception));
        }
    }

    // --------------------------------------------------
    // 3. Bloquer temporairement un créneau
    // --------------------------------------------------

    @Override
    public void holdSlot(
            HoldSlotRequest request,
            StreamObserver<SlotOperationResponse> responseObserver) {

        try {
            LocalDateTime startTime =
                LocalDateTime.parse(request.getStartTime());

            SlotHold hold = availabilityManager.holdSlot(
                request.getStylistId(),
                startTime,
                request.getDurationMinutes(),
                request.getReservationId()
            );

            SlotOperationResponse response =
                SlotOperationResponse.newBuilder()
                    .setSuccess(true)
                    .setMessage("Créneau temporairement bloqué.")
                    .setHoldId(hold.getId())
                    .setStatus(hold.getStatus().name())
                    .setExpiresAt(
                        hold.getExpiresAt() == null
                            ? ""
                            : hold.getExpiresAt().toString()
                    )
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception exception) {
            responseObserver.onError(toGrpcError(exception));
        }
    }

    // --------------------------------------------------
    // 4. Confirmer un blocage
    // --------------------------------------------------

    @Override
    public void confirmHold(
            ConfirmHoldRequest request,
            StreamObserver<SlotOperationResponse> responseObserver) {

        try {
            SlotHold hold = availabilityManager.confirmHold(
                request.getHoldId(),
                request.getReservationId()
            );

            SlotOperationResponse response =
                SlotOperationResponse.newBuilder()
                    .setSuccess(true)
                    .setMessage("Réservation confirmée.")
                    .setHoldId(hold.getId())
                    .setStatus(hold.getStatus().name())
                    .setExpiresAt("")
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception exception) {
            responseObserver.onError(toGrpcError(exception));
        }
    }

    // --------------------------------------------------
    // 5. Libérer un créneau
    // --------------------------------------------------

    @Override
    public void releaseHold(
            ReleaseHoldRequest request,
            StreamObserver<SlotOperationResponse> responseObserver) {

        try {
            SlotHold hold = availabilityManager.releaseHold(
                request.getHoldId(),
                request.getReservationId()
            );

            SlotOperationResponse response =
                SlotOperationResponse.newBuilder()
                    .setSuccess(true)
                    .setMessage("Opération de libération traitée.")
                    .setHoldId(hold.getId())
                    .setStatus(hold.getStatus().name())
                    .setExpiresAt("")
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (Exception exception) {
            responseObserver.onError(toGrpcError(exception));
        }
    }

    // --------------------------------------------------
    // Conversion des erreurs métier en statuts gRPC
    // --------------------------------------------------

   
    private RuntimeException toGrpcError(Exception exception) {

    if (exception instanceof IllegalArgumentException) {
        log.warn("Requête gRPC invalide : {}", exception.getMessage());

        return Status.INVALID_ARGUMENT
            .withDescription(exception.getMessage())
            .asRuntimeException();
    }

    if (exception instanceof java.time.DateTimeException) {
        log.warn("Format de date ou heure invalide : {}", exception.getMessage());

        return Status.INVALID_ARGUMENT
            .withDescription("Format de date ou heure invalide.")
            .asRuntimeException();
    }

    if (exception instanceof HoldNotFoundException) {
        return Status.NOT_FOUND
            .withDescription(exception.getMessage())
            .asRuntimeException();
    }

    if (exception instanceof SlotUnavailableException) {
        return Status.ALREADY_EXISTS
            .withDescription(exception.getMessage())
            .asRuntimeException();
    }

    if (exception instanceof SlotExpiredException
            || exception instanceof IllegalStateException) {

        return Status.FAILED_PRECONDITION
            .withDescription(exception.getMessage())
            .asRuntimeException();
    }

    // Afficher la véritable cause dans le terminal du serveur.
    log.error(
        "ERREUR INTERNE DANS AVAILABILITY SERVICE",
        exception
    );

    return Status.INTERNAL
        .withDescription("Une erreur interne est survenue.")
        .withCause(exception)
        .asRuntimeException();
    }

}
