
package com.haircutstyle.payment.endpoint;

import com.haircutstyle.payment.model.Payment;
import com.haircutstyle.payment.model.PaymentReceipt;
import com.haircutstyle.payment.model.PaymentMethod;
import com.haircutstyle.payment.model.InPersonFallbackReason;

import com.haircutstyle.payment.service.PaymentService;
import com.haircutstyle.payment.service.InitiatePaymentCommand;

import com.haircutstyle.payment.soap.contract.*;

import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

import java.time.LocalDateTime;

import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;

@Endpoint
public class PaymentEndpoint {

    private static final String NAMESPACE_URI =
            "http://haircutstyle.com/payment/v1";

    private final PaymentService paymentService;

    public PaymentEndpoint(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // ================================================
    // 1. INITIER UN PAIEMENT
    // ================================================

    @PayloadRoot(
            namespace = NAMESPACE_URI,
            localPart = "InitiatePaymentRequest"
    )
    @ResponsePayload
    public InitiatePaymentResponse initiatePayment(
            @RequestPayload InitiatePaymentRequest request) {

        InitiatePaymentCommand command = new InitiatePaymentCommand(
                request.getReservationId(),
                request.getIdempotencyKey(),
                request.getAmount(),

                request.getCurrency() == null
                        ? null : request.getCurrency().value(),

                request.getPaymentMethod() == null
                        ? null
                        : PaymentMethod.valueOf(
                                request.getPaymentMethod().value()
                        ),

                request.getApprovedBy(),
                request.getApprovalReference(),
                request.getPreviousPaymentId(),

                request.getFallbackReason() == null
                        ? null
                        : InPersonFallbackReason.valueOf(
                                request.getFallbackReason().value()
                        )
        );

        Payment payment = paymentService.initiatePayment(command);

        InitiatePaymentResponse response =
                new InitiatePaymentResponse();

        response.setPaymentId(payment.getId());
        response.setReservationId(payment.getReservationId());

        response.setStatus(
                com.haircutstyle.payment.soap.contract.PaymentStatus
                        .fromValue(payment.getStatus().name())
        );

        response.setMessage(
                payment.getProviderMessage() == null
                        ? "Paiement enregistré."
                        : payment.getProviderMessage()
        );

        response.setCreatedAt(
                toXmlDateTime(payment.getCreatedAt())
        );

        return response;
    }

    // ================================================
    // 2. CONSULTER LE STATUT D'UN PAIEMENT
    // ================================================

    @PayloadRoot(
            namespace = NAMESPACE_URI,
            localPart = "GetPaymentStatusRequest"
    )
    @ResponsePayload
    public GetPaymentStatusResponse getPaymentStatus(
            @RequestPayload GetPaymentStatusRequest request) {

        Payment payment = paymentService.getPaymentStatus(
                request.getPaymentId(),
                request.getIdempotencyKey()
        );

        GetPaymentStatusResponse response =
                new GetPaymentStatusResponse();

        response.setPaymentId(payment.getId());
        response.setReservationId(payment.getReservationId());

        response.setStatus(
                com.haircutstyle.payment.soap.contract.PaymentStatus
                        .fromValue(payment.getStatus().name())
        );

        response.setAmount(payment.getAmount());

        response.setCurrency(
                CurrencyCode.fromValue(payment.getCurrency())
        );

        response.setUpdatedAt(
                toXmlDateTime(payment.getUpdatedAt())
        );

        response.setProviderReference(
                payment.getProviderReference()
        );

        return response;
    }

    // ================================================
    // 3. RÉCUPÉRER UN REÇU
    // ================================================

    @PayloadRoot(
            namespace = NAMESPACE_URI,
            localPart = "GetReceiptRequest"
    )
    @ResponsePayload
    public GetReceiptResponse getReceipt(
            @RequestPayload GetReceiptRequest request) {

        PaymentReceipt receipt =
                paymentService.getReceipt(request.getPaymentId());

        GetReceiptResponse response = new GetReceiptResponse();

        response.setReceiptNumber(receipt.getReceiptNumber());
        response.setPaymentId(receipt.getPaymentId());
        response.setReservationId(receipt.getReservationId());
        response.setAmount(receipt.getAmount());

        response.setCurrency(
                CurrencyCode.fromValue(receipt.getCurrency())
        );

        response.setIssuedAt(
                toXmlDateTime(receipt.getIssuedAt())
        );

        return response;
    }

    // ================================================
    // CONVERSION DATE JAVA VERS DATE XML
    // ================================================

    private XMLGregorianCalendar toXmlDateTime(
            LocalDateTime dateTime) {

        try {
            return DatatypeFactory.newInstance()
                    .newXMLGregorianCalendar(dateTime.toString());

        } catch (DatatypeConfigurationException exception) {

            throw new IllegalStateException(
                    "Impossible de convertir la date XML.",
                    exception
            );
        }
    }
}
