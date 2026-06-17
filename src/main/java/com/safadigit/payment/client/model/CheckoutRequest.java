package com.safadigit.payment.client.model;

/** Demande d'encaissement (provider-agnostique sauf providerCode). */
public record CheckoutRequest(
        ProviderCode providerCode,
        long amount,
        String currency,
        String businessKey,
        String successUrl,
        String errorUrl,
        String customerMobile,
        String aggregatedMerchantId) {

    /**
     * Constructeur retro-compatible (sans sous-marchand Wave). Le sous-marchand agrege n'est utile
     * qu'en mode plateforme/agregateur : une marketplace attribue la transaction a un vendeur (am-...).
     */
    public CheckoutRequest(ProviderCode providerCode, long amount, String currency, String businessKey,
            String successUrl, String errorUrl, String customerMobile) {
        this(providerCode, amount, currency, businessKey, successUrl, errorUrl, customerMobile, null);
    }
}
