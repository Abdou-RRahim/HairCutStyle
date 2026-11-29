package com.haircutstyle.reservation.client;

import com.haircutstyle.availability.grpc.AvailabilityServiceGrpc;
import com.haircutstyle.availability.grpc.ConfirmHoldRequest;
import com.haircutstyle.availability.grpc.HoldSlotRequest;
import com.haircutstyle.availability.grpc.ReleaseHoldRequest;
import com.haircutstyle.availability.grpc.SlotOperationResponse;

import io.grpc.StatusRuntimeException;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
public class AvailabilityClient {

    private static final long DEADLINE_SECONDS = 3;

    private final AvailabilityServiceGrpc.AvailabilityServiceBlockingStub
            availabilityStub;

    public AvailabilityClient(
            AvailabilityServiceGrpc.AvailabilityServiceBlockingStub
                    availabilityStub) {
        this.availabilityStub = availabilityStub;
    }

    public SlotOperationResponse holdSlot(
            String stylistId,
            LocalDateTime startTime,
            int durationMinutes,
            String reservationId) {

        HoldSlotRequest request = HoldSlotRequest.newBuilder()
                .setStylistId(stylistId)
                .setStartTime(startTime.toString())
                .setDurationMinutes(durationMinutes)
                .setReservationId(reservationId)
                .build();

        return call("HoldSlot", () ->
                availabilityStub
                        .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                        .holdSlot(request)
        );
    }

    public SlotOperationResponse confirmHold(
            String holdId,
            String reservationId) {

        ConfirmHoldRequest request = ConfirmHoldRequest.newBuilder()
                .setHoldId(holdId)
                .setReservationId(reservationId)
                .build();

        return call("ConfirmHold", () ->
                availabilityStub
                        .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                        .confirmHold(request)
        );
    }

    public SlotOperationResponse releaseHold(
            String holdId,
            String reservationId,
            String reason) {

        ReleaseHoldRequest request = ReleaseHoldRequest.newBuilder()
                .setHoldId(holdId)
                .setReservationId(reservationId)
                .setReason(reason == null ? "" : reason)
                .build();

        return call("ReleaseHold", () ->
                availabilityStub
                        .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                        .releaseHold(request)
        );
    }

    private SlotOperationResponse call(
            String operation,
            Supplier<SlotOperationResponse> grpcCall) {
        try {
            return grpcCall.get();
        } catch (StatusRuntimeException exception) {
            throw new AvailabilityIntegrationException(operation, exception);
        }
    }
}