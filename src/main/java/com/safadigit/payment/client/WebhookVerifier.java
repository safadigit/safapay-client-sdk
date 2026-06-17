package com.safadigit.payment.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.safadigit.payment.client.internal.Hmac;
import com.safadigit.payment.client.model.PaymentEvent;

/**
 * Helper de verification des webhooks SafaPay (service -> produit) et de parsing des evenements.
 * Le produit verifie la signature {@code X-SafaPay-Signature} puis deduplique sur {@code eventId}.
 */
public class WebhookVerifier {

    private final ObjectMapper objectMapper;
    private final String secret;

    public WebhookVerifier(ObjectMapper objectMapper, String secret) {
        this.objectMapper = objectMapper;
        this.secret = secret;
    }

    /**
     * Verifie la signature.
     *
     * @param rawBody          corps brut exact recu
     * @param signatureHeader  en-tete {@code X-SafaPay-Signature: t=...,v1=...}
     * @return true si la signature est valide
     */
    public boolean verify(String rawBody, String signatureHeader) {
        if (signatureHeader == null || secret == null) {
            return false;
        }
        String timestamp = null;
        String signature = null;
        for (String part : signatureHeader.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals("t")) {
                timestamp = kv[1];
            } else if (kv.length == 2 && kv[0].equals("v1")) {
                signature = kv[1];
            }
        }
        if (timestamp == null || signature == null) {
            return false;
        }
        String expected = Hmac.sha256Hex(secret, timestamp + rawBody);
        return Hmac.constantTimeEquals(signature, expected);
    }

    /** Parse le corps en evenement typE. Verifiez la signature au prealable. */
    public PaymentEvent parse(String rawBody) {
        try {
            return objectMapper.readValue(rawBody, PaymentEvent.class);
        } catch (Exception e) {
            throw new PaymentClientException(400, "INVALID_EVENT", "Evenement illisible", false);
        }
    }
}
