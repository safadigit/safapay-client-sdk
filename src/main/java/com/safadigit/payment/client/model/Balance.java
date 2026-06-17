package com.safadigit.payment.client.model;

/** Solde d'un wallet. */
public record Balance(long amount, String currency, ProviderCode providerCode) {
}
