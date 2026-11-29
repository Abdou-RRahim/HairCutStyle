
package com.haircutstyle.payment.soap;

import com.haircutstyle.payment.exception.PaymentValidationException;
import com.haircutstyle.payment.exception.PaymentNotFoundException;
import com.haircutstyle.payment.exception.IdempotencyConflictException;
import com.haircutstyle.payment.exception.ReceiptNotAvailableException;

import com.haircutstyle.payment.soap.contract.PaymentFault;
import com.haircutstyle.payment.soap.contract.PaymentFaultCode;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import org.springframework.ws.soap.SoapFault;
import org.springframework.ws.soap.SoapFaultDetail;

import org.springframework.ws.soap.server.endpoint.AbstractSoapFaultDefinitionExceptionResolver;
import org.springframework.ws.soap.server.endpoint.SoapFaultDefinition;

import java.util.Locale;
import java.util.UUID;

@Component
public class PaymentSoapFaultResolver
        extends AbstractSoapFaultDefinitionExceptionResolver {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentSoapFaultResolver.class);

    private final JAXBContext jaxbContext;

    public PaymentSoapFaultResolver() {

        try {
            this.jaxbContext = JAXBContext.newInstance(PaymentFault.class);

        } catch (JAXBException exception) {

            throw new IllegalStateException(
                    "Impossible d'initialiser JAXB pour les SOAP Faults.",
                    exception
            );
        }

        // Donner la priorité à notre résolveur personnalisé.
        setOrder(Ordered.HIGHEST_PRECEDENCE);
    }

    // ================================================
    // 1. IDENTIFIER LE TYPE DE FAUTE
    // ================================================

    @Override
    protected SoapFaultDefinition getFaultDefinition(
            Object endpoint,
            Exception exception) {

        PaymentFaultCode code = resolveFaultCode(exception);

        // Les exceptions inconnues ne sont pas traitées ici.
        // Le résolveur standard pourra les prendre en charge.
        if (code == null) {
            return null;
        }

        SoapFaultDefinition definition = new SoapFaultDefinition();

        // Une erreur métier imputable à la requête du client.
        definition.setFaultCode(SoapFaultDefinition.CLIENT);

        definition.setFaultStringOrReason(
                getSafeMessage(exception)
        );

        definition.setLocale(Locale.FRENCH);

        return definition;
    }

    // ================================================
    // 2. AJOUTER LE DETAIL XML PAYMENTFAULT
    // ================================================

    @Override
    protected void customizeFault(
            Object endpoint,
            Exception exception,
            SoapFault fault) {

        PaymentFaultCode code = resolveFaultCode(exception);

        if (code == null) {
            return;
        }

        String correlationId = UUID.randomUUID().toString();

        PaymentFault paymentFault = new PaymentFault();

        paymentFault.setCode(code);
        paymentFault.setMessage(getSafeMessage(exception));
        paymentFault.setCorrelationId(correlationId);

        SoapFaultDetail detail = fault.addFaultDetail();

        try {

            // Créer un Marshaller par requête :
            // JAXBContext peut être partagé, Marshaller non.
            Marshaller marshaller = jaxbContext.createMarshaller();

            marshaller.setProperty(
                    Marshaller.JAXB_ENCODING,
                    "UTF-8"
            );

            marshaller.marshal(
                    paymentFault,
                    detail.getResult()
            );

            log.warn(
                    "SOAP business fault: code={}, correlationId={}, message={}",
                    code,
                    correlationId,
                    paymentFault.getMessage()
            );

        } catch (JAXBException exceptionDuringMarshalling) {

            throw new IllegalStateException(
                    "Impossible de générer le détail XML de la SOAP Fault.",
                    exceptionDuringMarshalling
            );
        }
    }

    // ================================================
    // 3. MAPPING DES EXCEPTIONS METIER
    // ================================================

    private PaymentFaultCode resolveFaultCode(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof PaymentValidationException) {
                return PaymentFaultCode.VALIDATION_ERROR;
            }

            if (current instanceof PaymentNotFoundException) {
                return PaymentFaultCode.PAYMENT_NOT_FOUND;
            }

            if (current instanceof IdempotencyConflictException) {
                return PaymentFaultCode.IDEMPOTENCY_CONFLICT;
            }

            if (current instanceof ReceiptNotAvailableException) {
                return PaymentFaultCode.RECEIPT_NOT_AVAILABLE;
            }

            current = current.getCause();
        }

        return null;
    }

    private String getSafeMessage(Exception exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return "Une erreur métier est survenue lors du traitement du paiement.";
        }

        return message;
    }
}
