package com.safadigit.payment.client.model;

/**
 * Demande de versement. {@code mobile} porte l'identifiant du beneficiaire ; son type
 * ({@code recipientType} : MSISDN telephone ou CODE marchand) et {@code receiveNotification}
 * (notification provider de fin d'operation) sont optionnels — defauts service : MSISDN, true.
 */
public record PayoutRequest(
        ProviderCode providerCode,
        long amount,
        String currency,
        String mobile,
        String beneficiaryName,
        String paymentReason,
        String businessKey,
        String aggregatedMerchantId,
        RecipientType recipientType,
        Boolean receiveNotification) {

    /** Sans champs OM optionnels (recipientType/receiveNotification aux defauts service). */
    public PayoutRequest(ProviderCode providerCode, long amount, String currency, String mobile,
            String beneficiaryName, String paymentReason, String businessKey, String aggregatedMerchantId) {
        this(providerCode, amount, currency, mobile, beneficiaryName, paymentReason, businessKey,
                aggregatedMerchantId, null, null);
    }

    /** Constructeur retro-compatible (sans sous-marchand Wave ni champs OM). */
    public PayoutRequest(ProviderCode providerCode, long amount, String currency, String mobile,
            String beneficiaryName, String paymentReason, String businessKey) {
        this(providerCode, amount, currency, mobile, beneficiaryName, paymentReason, businessKey, null);
    }
}
