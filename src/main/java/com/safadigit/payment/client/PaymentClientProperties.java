package com.safadigit.payment.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration du SDK client SafaPay.
 *
 * @param baseUrl        URL de base du service SafaPay (ex. https://pay.safadigit.com)
 * @param tokenUrl       endpoint token Keycloak (client_credentials)
 * @param clientId       client Keycloak de l'application
 * @param clientSecret   secret du client Keycloak
 * @param webhookSecret  secret de verification des webhooks service -> produit
 * @param maxRetries     nombre de tentatives sur erreurs transitoires (5xx/429)
 * @param retryBackoffMs backoff de base entre tentatives (ms)
 */
@ConfigurationProperties(prefix = "safapay.client")
public record PaymentClientProperties(
        String baseUrl,
        String tokenUrl,
        String clientId,
        String clientSecret,
        String webhookSecret,
        Integer maxRetries,
        Long retryBackoffMs) {

    public PaymentClientProperties {
        if (maxRetries == null) {
            maxRetries = 3;
        }
        if (retryBackoffMs == null) {
            retryBackoffMs = 300L;
        }
    }
}
