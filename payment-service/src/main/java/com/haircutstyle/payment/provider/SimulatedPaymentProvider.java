package com.haircutstyle.payment.provider;

import com.haircutstyle.payment.model.Payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class SimulatedPaymentProvider implements PaymentProvider {

    private static final Logger log =
        LoggerFactory.getLogger(SimulatedPaymentProvider.class);
    private final ProviderOutcome configuredOutcome;

    public SimulatedPaymentProvider(
            @Value("${haircutstyle.payment.simulator.outcome:SUCCEEDED}")
            String configuredOutcome) {

        try {
            this.configuredOutcome = ProviderOutcome.valueOf(
                    configuredOutcome.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Résultat de simulation invalide : "
                    + configuredOutcome,
                    exception
            );
        }

        log.info(
        "PAYMENT SIMULATOR CONFIGURED OUTCOME: {}",
        this.configuredOutcome);
    }

    

    @Override
    public PaymentProviderResult process(Payment payment) {

        return switch (configuredOutcome) {

            case SUCCEEDED -> new PaymentProviderResult(
                    ProviderOutcome.SUCCEEDED,
                    "SIM-" + UUID.randomUUID(),
                    "Paiement accepté par le fournisseur simulé."
            );

            case FAILED -> new PaymentProviderResult(
                    ProviderOutcome.FAILED,
                    null,
                    "Paiement refusé par le fournisseur simulé."
            );

            case UNKNOWN -> new PaymentProviderResult(
                    ProviderOutcome.UNKNOWN,
                    null,
                    "Résultat du paiement incertain. Vérification nécessaire."
            );
        };
    }
}