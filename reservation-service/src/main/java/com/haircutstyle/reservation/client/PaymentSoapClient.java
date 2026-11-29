package com.haircutstyle.reservation.client;

import com.haircutstyle.reservation.client.soap.contract.CurrencyCode;
import com.haircutstyle.reservation.client.soap.contract.InitiatePaymentRequest;
import com.haircutstyle.reservation.client.soap.contract.InitiatePaymentResponse;
import com.haircutstyle.reservation.client.soap.contract.PaymentMethod;

import org.springframework.stereotype.Component;
import org.springframework.ws.WebServiceException;
import org.springframework.ws.client.core.WebServiceTemplate;

import java.math.BigDecimal;

@Component
public class PaymentSoapClient {

    private final WebServiceTemplate webServiceTemplate;

    public PaymentSoapClient(WebServiceTemplate paymentWebServiceTemplate) {
        this.webServiceTemplate = paymentWebServiceTemplate;
    }

    public InitiatePaymentResponse initiateOnlinePayment(
            String reservationId,
            String idempotencyKey,
            BigDecimal amount) {

        InitiatePaymentRequest request = new InitiatePaymentRequest();
        request.setReservationId(reservationId);
        request.setIdempotencyKey(idempotencyKey);
        request.setAmount(amount);
        request.setCurrency(CurrencyCode.fromValue("TND"));
        request.setPaymentMethod(PaymentMethod.fromValue("ONLINE"));

        try {
            Object response = webServiceTemplate.marshalSendAndReceive(request);

            if (response instanceof InitiatePaymentResponse paymentResponse) {
                return paymentResponse;
            }

            throw new PaymentIntegrationException(
                    "Payment a renvoyé un type de réponse inattendu."
            );
        } catch (WebServiceException exception) {
            throw new PaymentIntegrationException(
                    "Impossible d'initier le paiement auprès de Payment.",
                    exception
            );
        }
    }
}