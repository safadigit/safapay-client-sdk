package com.safadigit.payment.client.internal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.safadigit.payment.client.PaymentClientProperties;
import java.time.Instant;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** Gere le token Keycloak client_credentials : cache + refresh sur expiration. */
public class TokenManager {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final PaymentClientProperties properties;

    private volatile String token;
    private volatile Instant expiresAt = Instant.EPOCH;

    public TokenManager(RestClient.Builder restClientBuilder, ObjectMapper objectMapper,
                        PaymentClientProperties properties) {
        this.restClient = restClientBuilder.build();
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public synchronized String bearer() {
        if (token != null && expiresAt.isAfter(Instant.now().plusSeconds(30))) {
            return token;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());

        String body = restClient.post()
                .uri(properties.tokenUrl())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(String.class);
        try {
            JsonNode json = objectMapper.readTree(body == null ? "{}" : body);
            token = json.path("access_token").asText(null);
            expiresAt = Instant.now().plusSeconds(json.path("expires_in").asLong(300));
            return token;
        } catch (Exception e) {
            throw new IllegalStateException("Reponse token Keycloak illisible", e);
        }
    }
}
