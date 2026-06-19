package com.safadigit.payment.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.safadigit.payment.client.internal.TokenManager;
import com.safadigit.payment.client.model.Balance;
import com.safadigit.payment.client.model.CheckoutRequest;
import com.safadigit.payment.client.model.CheckoutResponse;
import com.safadigit.payment.client.model.PayoutRequest;
import com.safadigit.payment.client.model.PayoutResponse;
import com.safadigit.payment.client.model.ProviderCode;
import com.safadigit.payment.client.model.RefundRequest;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Client typE de l'API produit SafaPay. Genere l'{@code Idempotency-Key}, propage le token
 * Keycloak, reessaie sur erreurs transitoires (5xx/429) et normalise les erreurs.
 */
public class PaymentClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final TokenManager tokenManager;
    private final PaymentClientProperties properties;

    public PaymentClient(RestClient.Builder restClientBuilder, ObjectMapper objectMapper,
                         TokenManager tokenManager, PaymentClientProperties properties) {
        this.restClient = restClientBuilder.baseUrl(properties.baseUrl()).build();
        this.objectMapper = objectMapper;
        this.tokenManager = tokenManager;
        this.properties = properties;
    }

    public CheckoutResponse createCheckout(CheckoutRequest request) {
        return createCheckout(request, UUID.randomUUID().toString());
    }

    public CheckoutResponse createCheckout(CheckoutRequest request, String idempotencyKey) {
        return post("/v1/checkouts", request, idempotencyKey, CheckoutResponse.class);
    }

    public CheckoutResponse getCheckout(String paymentId) {
        return get("/v1/checkouts/" + paymentId, CheckoutResponse.class);
    }

    /** Remboursement total (refund natif), cle d'idempotence generee. */
    public CheckoutResponse refund(String paymentId) {
        return refund(paymentId, null, UUID.randomUUID().toString());
    }

    /** Remboursement parametre (montant partiel et/ou {@code viaPayout}), cle d'idempotence generee. */
    public CheckoutResponse refund(String paymentId, RefundRequest request) {
        return refund(paymentId, request, UUID.randomUUID().toString());
    }

    /**
     * Remboursement avec cle d'idempotence explicite : rejouer la meme cle renvoie le meme remboursement
     * (zero doublon). {@code request} peut etre {@code null} pour un remboursement total natif.
     */
    public CheckoutResponse refund(String paymentId, RefundRequest request, String idempotencyKey) {
        return post("/v1/checkouts/" + paymentId + "/refund", request, idempotencyKey, CheckoutResponse.class);
    }

    public PayoutResponse createPayout(PayoutRequest request) {
        return createPayout(request, UUID.randomUUID().toString());
    }

    public PayoutResponse createPayout(PayoutRequest request, String idempotencyKey) {
        return post("/v1/payouts", request, idempotencyKey, PayoutResponse.class);
    }

    public PayoutResponse getPayout(String payoutId) {
        return get("/v1/payouts/" + payoutId, PayoutResponse.class);
    }

    public PayoutResponse reversePayout(String payoutId) {
        return post("/v1/payouts/" + payoutId + "/reverse", null, null, PayoutResponse.class);
    }

    public Balance getBalance(ProviderCode provider) {
        return get("/v1/balance?provider=" + provider, Balance.class);
    }

    // ---- internes ----

    private <T> T get(String path, Class<T> type) {
        return withRetry(() -> restClient.get().uri(path)
                .header("Authorization", "Bearer " + tokenManager.bearer())
                .retrieve().body(type));
    }

    private <T> T post(String path, Object body, String idempotencyKey, Class<T> type) {
        return withRetry(() -> {
            RestClient.RequestBodySpec spec = restClient.post().uri(path)
                    .header("Authorization", "Bearer " + tokenManager.bearer())
                    .contentType(MediaType.APPLICATION_JSON);
            if (idempotencyKey != null) {
                spec = spec.header("Idempotency-Key", idempotencyKey);
            }
            return (body == null ? spec : spec.body(body)).retrieve().body(type);
        });
    }

    private <T> T withRetry(Supplier<T> call) {
        int attempt = 0;
        while (true) {
            try {
                return call.get();
            } catch (RestClientResponseException e) {
                if (isRetryable(e.getStatusCode()) && attempt < properties.maxRetries()) {
                    backoff(attempt++);
                    continue;
                }
                throw mapError(e);
            }
        }
    }

    private boolean isRetryable(HttpStatusCode status) {
        return status.is5xxServerError() || status.value() == 429;
    }

    private void backoff(int attempt) {
        try {
            Thread.sleep(properties.retryBackoffMs() * (1L << attempt));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private PaymentClientException mapError(RestClientResponseException e) {
        try {
            JsonNode json = objectMapper.readTree(e.getResponseBodyAsString());
            return new PaymentClientException(
                    e.getStatusCode().value(),
                    json.path("code").asText("PROVIDER_ERROR"),
                    json.path("message").asText(e.getMessage()),
                    json.path("retryable").asBoolean(false));
        } catch (Exception parse) {
            return new PaymentClientException(e.getStatusCode().value(),
                    "HTTP_ERROR", e.getMessage(), isRetryable(e.getStatusCode()));
        }
    }
}
