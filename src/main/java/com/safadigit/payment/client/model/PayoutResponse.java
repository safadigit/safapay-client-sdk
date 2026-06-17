package com.safadigit.payment.client.model;

/** Reponse de versement normalisee. */
public record PayoutResponse(
        String payoutId,
        TransactionStatus status,
        ProviderCode providerCode,
        String providerRef,
        long amount,
        Long fee,
        String currency,
        String beneficiary,
        String businessKey) {
}
