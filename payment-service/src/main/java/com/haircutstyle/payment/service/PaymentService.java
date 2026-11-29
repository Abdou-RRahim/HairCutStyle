
package com.haircutstyle.payment.service;

import com.haircutstyle.payment.exception.IdempotencyConflictException;
import com.haircutstyle.payment.exception.PaymentNotFoundException;
import com.haircutstyle.payment.exception.PaymentValidationException;
import com.haircutstyle.payment.exception.ReceiptNotAvailableException;
import com.haircutstyle.payment.model.InPersonFallbackReason;
import com.haircutstyle.payment.model.Payment;
import com.haircutstyle.payment.model.PaymentReceipt;
import com.haircutstyle.payment.model.PaymentStatus;
import com.haircutstyle.payment.model.PaymentMethod;

import com.haircutstyle.payment.repository.PaymentRepository;
import com.haircutstyle.payment.repository.PaymentReceiptRepository;

import com.haircutstyle.payment.provider.PaymentProvider;
import com.haircutstyle.payment.provider.PaymentProviderResult;
import com.haircutstyle.payment.provider.ProviderOutcome;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import java.util.Objects;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentReceiptRepository receiptRepository;
    private final PaymentProvider paymentProvider;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentReceiptRepository receiptRepository,
            PaymentProvider paymentProvider) {

        this.paymentRepository = paymentRepository;
        this.receiptRepository = receiptRepository;
        this.paymentProvider = paymentProvider;
    }

    // ==================================================
    // 1. INITIER UN PAIEMENT
    // ==================================================

    @Transactional
    public Payment initiatePayment(InitiatePaymentCommand command) {

        BigDecimal amount = validateAndNormalize(command);

        // Vérifier l'idempotence avant toute nouvelle opération.
        var existing = paymentRepository.findByIdempotencyKey(
                command.idempotencyKey().trim()
        );

        if (existing.isPresent()) {

            Payment previous = existing.get();

            if (sameRequest(previous, command, amount)) {
                return previous;
            }

            throw new IdempotencyConflictException(
                    "Cette clé d'idempotence est déjà utilisée "
                    + "avec des données différentes."
            );
        }

        // Le paiement en personne nécessite une tentative
        // précédente en ligne, connue comme échouée.
        if (command.paymentMethod() == PaymentMethod.IN_PERSON) {
            validateInPersonFallback(command);
        }

        Payment payment = new Payment(
                command.reservationId().trim(),
                command.idempotencyKey().trim(),
                amount,
                command.currency(),
                command.paymentMethod(),
                normalizeOptional(command.approvedBy()),
                normalizeOptional(command.approvalReference()),
                normalizeOptional(command.previousPaymentId()),
                command.fallbackReason()
        );

        // Enregistrer d'abord le paiement avec le statut PENDING.
        paymentRepository.saveAndFlush(payment);

        if (payment.getPaymentMethod() == PaymentMethod.IN_PERSON) {

            payment.markInPersonSucceeded(
                    payment.getApprovalReference()
            );

        } else {

            // Appeler le fournisseur simulé.
            processOnlinePayment(payment);
        }

        paymentRepository.saveAndFlush(payment);

        // Un reçu est créé uniquement pour un paiement réussi.
        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            createReceiptIfAbsent(payment);
        }

        return payment;
    }

    // ==================================================
    // 2. TRAITER UN PAIEMENT EN LIGNE
    // ==================================================

    private void processOnlinePayment(Payment payment) {

        try {

            PaymentProviderResult result =
                    paymentProvider.process(payment);

            if (result == null || result.outcome() == null) {

                payment.markUnknown(
                        "Réponse invalide du fournisseur. "
                        + "Vérification nécessaire."
                );

                return;
            }

            switch (result.outcome()) {

                case SUCCEEDED -> {

                    if (result.providerReference() == null
                            || result.providerReference().isBlank()) {

                        payment.markUnknown(
                                "Succès annoncé sans référence fournisseur. "
                                + "Vérification nécessaire."
                        );

                    } else {

                        payment.markSucceeded(
                                result.providerReference()
                        );
                    }
                }

                case FAILED -> payment.markFailed(
                        result.message()
                );

                case UNKNOWN -> payment.markUnknown(
                        result.message()
                );
            }

        } catch (Exception exception) {

            // Une exception réseau ne signifie pas forcément
            // que le paiement a échoué.
            payment.markUnknown(
                    "Résultat incertain du fournisseur. "
                    + "Consulter le statut avant toute nouvelle tentative."
            );
        }
    }

    // ==================================================
    // 3. VALIDER LE RECOURS AU PAIEMENT EN PERSONNE
    // ==================================================

    
        private void validateInPersonFallback(
                InitiatePaymentCommand command) {

            if (isBlank(command.approvedBy())
                    || isBlank(command.approvalReference())
                    || isBlank(command.previousPaymentId())
                    || command.fallbackReason() == null) {

                throw new PaymentValidationException(
                        "Le paiement en personne exige une approbation, "
                        + "une référence, une tentative précédente "
                        + "et une justification."
                );
            }

            Payment previous = paymentRepository
                    .findByIdAndReservationId(
                            command.previousPaymentId().trim(),
                            command.reservationId().trim()
                    )
                    .orElseThrow(() -> new PaymentValidationException(
                            "La tentative précédente est introuvable "
                            + "pour cette réservation."
                    ));

            if (previous.getPaymentMethod() != PaymentMethod.ONLINE) {
                throw new PaymentValidationException(
                        "La tentative précédente doit être un paiement en ligne."
                );
            }

            if (previous.getAmount().compareTo(command.amount()) != 0
                    || !previous.getCurrency().equals(command.currency())) {

                throw new PaymentValidationException(
                        "Le montant et la devise doivent correspondre "
                        + "à la tentative précédente."
                );
            }

            if (command.fallbackReason()
                    == com.haircutstyle.payment.model.InPersonFallbackReason.ONLINE_PAYMENT_FAILED
                    && previous.getStatus() != PaymentStatus.FAILED) {

                throw new PaymentValidationException(
                        "La tentative précédente doit être un échec confirmé."
                );
            }

           if (previous.getStatus() != PaymentStatus.FAILED) {
                String message;

                if (command.fallbackReason()
                        == InPersonFallbackReason.ONLINE_PAYMENT_FAILED) {
                    message = "La tentative précédente doit être un échec confirmé.";
                } else {
                    message = "Le résultat de la tentative précédente doit être "
                            + "réconcilié et confirmé comme FAILED avant "
                            + "tout paiement en personne.";
                }

                throw new PaymentValidationException(message);
            }
        }

    // ==================================================
    // 4. CONSULTER LE STATUT D'UN PAIEMENT
    // ==================================================

    @Transactional(readOnly = true)
    public Payment getPaymentStatus(
            String paymentId,
            String idempotencyKey) {

        boolean hasPaymentId = !isBlank(paymentId);
        boolean hasIdempotencyKey = !isBlank(idempotencyKey);

        if (hasPaymentId == hasIdempotencyKey) {

            throw new PaymentValidationException(
                    "Fournir exactement un identifiant de paiement "
                    + "ou une clé d'idempotence."
            );
        }

        if (hasPaymentId) {

            return paymentRepository.findById(paymentId.trim())
                    .orElseThrow(() -> new PaymentNotFoundException(
                            "Paiement introuvable : " + paymentId
                    ));
        }

        return paymentRepository.findByIdempotencyKey(
                idempotencyKey.trim()
        ).orElseThrow(() -> new PaymentNotFoundException(
                "Aucun paiement trouvé pour cette clé d'idempotence."
        ));
    }

    // ==================================================
    // 5. RÉCUPÉRER UN REÇU
    // ==================================================

    @Transactional(readOnly = true)
    public PaymentReceipt getReceipt(String paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(
                        "Paiement introuvable : " + paymentId
                ));

        if (payment.getStatus() != PaymentStatus.SUCCEEDED) {

            throw new ReceiptNotAvailableException(
                    "Aucun reçu disponible : le paiement "
                    + "n'a pas été confirmé."
            );
        }

        return receiptRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new ReceiptNotAvailableException(
                        "Le reçu de ce paiement n'est pas disponible."
                ));
    }

    // ==================================================
    // 6. CRÉER UN REÇU SANS DUPLICATION
    // ==================================================

    private void createReceiptIfAbsent(Payment payment) {

        if (receiptRepository.findByPaymentId(payment.getId()).isPresent()) {
            return;
        }

        PaymentReceipt receipt = new PaymentReceipt(
                "HCS-" + UUID.randomUUID()
                        .toString()
                        .substring(0, 8)
                        .toUpperCase(),
                payment.getId(),
                payment.getReservationId(),
                payment.getAmount(),
                payment.getCurrency()
        );

        receiptRepository.save(receipt);
    }

    // ==================================================
    // 7. VALIDATION DE LA DEMANDE
    // ==================================================

    private BigDecimal validateAndNormalize(
            InitiatePaymentCommand command) {

        if (command == null) {
            throw new PaymentValidationException(
                    "La demande de paiement est obligatoire."
            );
        }

        validateRequiredString(
                command.reservationId(),
                "L'identifiant de réservation"
        );

        validateRequiredString(
                command.idempotencyKey(),
                "La clé d'idempotence"
        );

        validateLength(command.reservationId(), 100, "reservationId");
        validateLength(command.idempotencyKey(), 150, "idempotencyKey");

        if (command.amount() == null
                || command.amount().signum() <= 0) {

            throw new PaymentValidationException(
                    "Le montant doit être strictement positif."
            );
        }

        final BigDecimal amount;

        try {

            amount = command.amount().setScale(
                    3,
                    RoundingMode.UNNECESSARY
            );

        } catch (ArithmeticException exception) {

            throw new PaymentValidationException(
                    "Le montant ne doit pas contenir plus de "
                    + "trois décimales non nulles."
            );
        }

        if (amount.precision() > 12) {

            throw new PaymentValidationException(
                    "Le montant dépasse la précision autorisée."
            );
        }

        if (!"TND".equals(command.currency())) {

            throw new PaymentValidationException(
                    "La seule devise actuellement acceptée est TND."
            );
        }

        if (command.paymentMethod() == null) {

            throw new PaymentValidationException(
                    "Le moyen de paiement est obligatoire."
            );
        }

        if (command.paymentMethod() == PaymentMethod.ONLINE) {

            if (!isBlank(command.approvedBy())
                    || !isBlank(command.approvalReference())
                    || !isBlank(command.previousPaymentId())
                    || command.fallbackReason() != null) {

                throw new PaymentValidationException(
                        "Les informations de paiement en personne "
                        + "ne doivent pas accompagner un paiement en ligne."
                );
            }
        }

        validateOptionalLength(command.approvedBy(), 100, "approvedBy");
        validateOptionalLength(command.approvalReference(), 150, "approvalReference");
        validateOptionalLength(command.previousPaymentId(), 36, "previousPaymentId");

        return amount;
    }

    // ==================================================
    // 8. VÉRIFIER L'IDEMPOTENCE
    // ==================================================

    private boolean sameRequest(
            Payment existing,
            InitiatePaymentCommand command,
            BigDecimal amount) {

        return existing.getReservationId().equals(
                    command.reservationId().trim()
                )
                && existing.getIdempotencyKey().equals(
                    command.idempotencyKey().trim()
                )
                && existing.getAmount().compareTo(amount) == 0
                && existing.getCurrency().equals(command.currency())
                && existing.getPaymentMethod() == command.paymentMethod()
                && sameOptional(existing.getApprovedBy(), command.approvedBy())
                && sameOptional(existing.getApprovalReference(), command.approvalReference())
                && sameOptional(existing.getPreviousPaymentId(), command.previousPaymentId())
                && existing.getFallbackReason() == command.fallbackReason();
    }

    // ==================================================
    // 9. UTILITAIRES
    // ==================================================

    private void validateRequiredString(String value, String field) {

        if (isBlank(value)) {
            throw new PaymentValidationException(
                    field + " est obligatoire."
            );
        }
    }

    private void validateLength(String value, int maximum, String field) {

        if (value.trim().length() > maximum) {
            throw new PaymentValidationException(
                    field + " dépasse la longueur autorisée."
            );
        }
    }

    private void validateOptionalLength(
            String value,
            int maximum,
            String field) {

        if (value != null) {
            validateLength(value, maximum, field);
        }
    }

    private boolean sameOptional(String first, String second) {

        return Objects.equals(
                normalizeOptional(first),
                normalizeOptional(second)
        );
    }

    private String normalizeOptional(String value) {

        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
