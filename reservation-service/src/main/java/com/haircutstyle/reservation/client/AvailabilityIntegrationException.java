package com.haircutstyle.reservation.client;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;

public class AvailabilityIntegrationException extends RuntimeException {

    private final Status.Code grpcCode;

    public AvailabilityIntegrationException(
            String operation,
            StatusRuntimeException cause) {
        super(
                "L'appel " + operation + " vers Availability a échoué : "
                        + cause.getStatus().getCode(),
                cause
        );
        this.grpcCode = cause.getStatus().getCode();
    }

    public Status.Code getGrpcCode() {
        return grpcCode;
    }
}