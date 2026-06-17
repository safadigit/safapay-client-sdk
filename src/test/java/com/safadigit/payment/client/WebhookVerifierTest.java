package com.safadigit.payment.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.safadigit.payment.client.internal.Hmac;
import com.safadigit.payment.client.model.PaymentEvent;
import com.safadigit.payment.client.model.TransactionStatus;
import org.junit.jupiter.api.Test;

class WebhookVerifierTest {

    private static final String SECRET = "whsec-service-123";
    private final WebhookVerifier verifier = new WebhookVerifier(new ObjectMapper(), SECRET);

    @Test
    void shouldAcceptValidSignatureAndParseEvent() {
        String body = "{\"eventId\":\"e-1\",\"eventType\":\"PAYMENT_SUCCEEDED\",\"appCode\":\"VALIDEL\","
                + "\"paymentId\":\"p-1\",\"businessKey\":\"cmd-1\",\"providerCode\":\"WAVE\","
                + "\"status\":\"SUCCEEDED\",\"amount\":10000,\"currency\":\"XOF\"}";
        String timestamp = "1700000000";
        String header = "t=" + timestamp + ",v1=" + Hmac.sha256Hex(SECRET, timestamp + body);

        assertThat(verifier.verify(body, header)).isTrue();

        PaymentEvent event = verifier.parse(body);
        assertThat(event.eventId()).isEqualTo("e-1");
        assertThat(event.status()).isEqualTo(TransactionStatus.SUCCEEDED);
    }

    @Test
    void shouldRejectTamperedSignature() {
        String body = "{\"eventId\":\"e-2\"}";
        assertThat(verifier.verify(body, "t=1700000000,v1=deadbeef")).isFalse();
    }

    @Test
    void shouldParseEventWithUnknownFutureFields() {
        // L'ObjectMapper du SDK (auto-configuration) ignore les champs inconnus -> compat ascendante.
        WebhookVerifier lenient = new WebhookVerifier(
                new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false), SECRET);
        String body = "{\"eventId\":\"e-3\",\"eventType\":\"PAYMENT_SUCCEEDED\",\"status\":\"SUCCEEDED\","
                + "\"qrCode\":\"00020101\",\"futureField\":\"ignored\"}";

        PaymentEvent event = lenient.parse(body);

        assertThat(event.eventId()).isEqualTo("e-3");
        assertThat(event.status()).isEqualTo(TransactionStatus.SUCCEEDED);
    }
}
