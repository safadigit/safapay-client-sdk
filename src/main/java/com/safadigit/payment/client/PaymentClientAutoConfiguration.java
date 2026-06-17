package com.safadigit.payment.client;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.safadigit.payment.client.internal.TokenManager;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

/**
 * Auto-configuration du SDK SafaPay. Active des qu'une {@code safapay.client.base-url} est fournie ;
 * expose {@link PaymentClient} et {@link WebhookVerifier} prets a injecter.
 */
@AutoConfiguration
@EnableConfigurationProperties(PaymentClientProperties.class)
@ConditionalOnProperty(prefix = "safapay.client", name = "base-url")
public class PaymentClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ObjectMapper safapayObjectMapper() {
        // Tolerant aux champs inconnus : le service peut ajouter des champs sans casser les clients SDK existants.
        return new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Bean
    @ConditionalOnMissingBean
    public TokenManager safapayTokenManager(ObjectMapper safapayObjectMapper,
                                            PaymentClientProperties properties) {
        return new TokenManager(RestClient.builder(), safapayObjectMapper, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public PaymentClient paymentClient(ObjectMapper safapayObjectMapper, TokenManager safapayTokenManager,
                                       PaymentClientProperties properties) {
        return new PaymentClient(RestClient.builder(), safapayObjectMapper, safapayTokenManager, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public WebhookVerifier safapayWebhookVerifier(ObjectMapper safapayObjectMapper,
                                                  PaymentClientProperties properties) {
        return new WebhookVerifier(safapayObjectMapper, properties.webhookSecret());
    }
}
