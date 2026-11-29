package com.haircutstyle.reservation.service;

import com.haircutstyle.availability.grpc.SlotOperationResponse;
import com.haircutstyle.reservation.client.AvailabilityClient;
import com.haircutstyle.reservation.client.CatalogClient;
import com.haircutstyle.reservation.client.CatalogServiceResponse;
import com.haircutstyle.reservation.client.PaymentSoapClient;
import com.haircutstyle.reservation.client.soap.contract.InitiatePaymentResponse;
import com.haircutstyle.reservation.client.soap.contract.PaymentStatus;
import com.haircutstyle.reservation.dto.CreateReservationRequest;
import com.haircutstyle.reservation.model.Reservation;
import com.haircutstyle.reservation.model.ReservationStatus;
import com.haircutstyle.reservation.repository.ReservationRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private CatalogClient catalogClient;

    @Mock
    private AvailabilityClient availabilityClient;

    @Mock
    private PaymentSoapClient paymentSoapClient;

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService(
                reservationRepository,
                catalogClient,
                availabilityClient,
                paymentSoapClient
        );
    }

    @Test
    void createShouldConfirmReservationWhenPaymentSucceeds() {
        LocalDateTime startTime = LocalDateTime.now().plusDays(2);

        CreateReservationRequest request = new CreateReservationRequest(
                "client-1",
                12L,
                "stylist-1",
                startTime
        );

        CatalogServiceResponse offering = new CatalogServiceResponse(
                12L,
                "Coupe",
                "Coupe classique",
                "Coiffure",
                new BigDecimal("35.00"),
                "TND",
                30,
                true
        );

        SlotOperationResponse holdResponse =
                SlotOperationResponse.newBuilder()
                        .setSuccess(true)
                        .setHoldId("hold-1")
                        .build();

        SlotOperationResponse confirmationResponse =
                SlotOperationResponse.newBuilder()
                        .setSuccess(true)
                        .setHoldId("hold-1")
                        .build();

        InitiatePaymentResponse paymentResponse =
                new InitiatePaymentResponse();
        paymentResponse.setPaymentId("payment-1");
        paymentResponse.setStatus(
                PaymentStatus.fromValue("SUCCEEDED")
        );

        when(reservationRepository.findByIdempotencyKey("key-1"))
                .thenReturn(Optional.empty());
        when(catalogClient.getService(12L)).thenReturn(offering);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(availabilityClient.holdSlot(
                org.mockito.ArgumentMatchers.eq("stylist-1"),
                org.mockito.ArgumentMatchers.eq(startTime),
                org.mockito.ArgumentMatchers.eq(30),
                any(String.class)
        )).thenReturn(holdResponse);
        when(paymentSoapClient.initiateOnlinePayment(
                any(String.class),
                org.mockito.ArgumentMatchers.eq("key-1"),
                org.mockito.ArgumentMatchers.eq(new BigDecimal("35.00"))
        )).thenReturn(paymentResponse);
        when(availabilityClient.confirmHold(
                org.mockito.ArgumentMatchers.eq("hold-1"),
                org.mockito.ArgumentMatchers.any(String.class)
        )).thenReturn(confirmationResponse);

        var result = reservationService.create(request, "key-1");

        assertThat(result.status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(result.amount()).isEqualByComparingTo("35.00");
        assertThat(result.holdId()).isEqualTo("hold-1");
        assertThat(result.paymentId()).isEqualTo("payment-1");

        verify(availabilityClient).confirmHold(
                "hold-1",
                result.id()
        );
    }
}
