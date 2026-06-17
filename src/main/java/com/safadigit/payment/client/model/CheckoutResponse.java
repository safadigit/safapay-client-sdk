package com.safadigit.payment.client.model;

/** Reponse d'encaissement normalisee. */
public record CheckoutResponse(
        String paymentId,
        TransactionStatus status,
        String launchUrl,
        String qrCode,
        ProviderCode providerCode,
        String providerRef,
        long amount,
        String currency,
        String businessKey) {
}
