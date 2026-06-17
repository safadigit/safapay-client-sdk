package com.safadigit.payment.client.model;

/**
 * Evenement normalise recu du service sur le webhook du produit. Le produit le deduplique
 * sur {@code eventId} apres avoir verifie la signature.
 */
public record PaymentEvent(
        String eventId,
        String eventType,
        String appCode,
        String paymentId,
        String businessKey,
        ProviderCode providerCode,
        TransactionStatus status,
        Long amount,
        String currency) {
}
