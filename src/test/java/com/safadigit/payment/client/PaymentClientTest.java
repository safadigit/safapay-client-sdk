package com.safadigit.payment.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.safadigit.payment.client.internal.TokenManager;
import com.safadigit.payment.client.model.Balance;
import com.safadigit.payment.client.model.CheckoutRequest;
import com.safadigit.payment.client.model.CheckoutResponse;
import com.safadigit.payment.client.model.ProviderCode;
import com.safadigit.payment.client.model.RefundRequest;
import com.safadigit.payment.client.model.TransactionStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

class PaymentClientTest {

    private WireMockServer wireMock;
    private PaymentClient client;

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMock.start();
        wireMock.stubFor(post(urlEqualTo("/token")).willReturn(aResponse()
                .withStatus(200).withHeader("Content-Type", "application/json")
                .withBody("{\"access_token\":\"tok-1\",\"expires_in\":3600}")));

        PaymentClientProperties props = new PaymentClientProperties(
                wireMock.baseUrl(), wireMock.baseUrl() + "/token", "validel", "secret",
                "whsec", 3, 5L);
        RestClient.Builder builder = RestClient.builder()
                .requestFactory(new SimpleClientHttpRequestFactory());
        TokenManager tokenManager = new TokenManager(builder, new ObjectMapper(), props);
        client = new PaymentClient(builder, new ObjectMapper(), tokenManager, props);
    }

    @AfterEach
    void tearDown() {
        wireMock.stop();
    }

    private CheckoutRequest request() {
        return new CheckoutRequest(ProviderCode.WAVE, 10000, "XOF", "cmd-1", null, null, null);
    }

    @Test
    void shouldCreateCheckoutWithIdempotencyKeyAndBearer() {
        wireMock.stubFor(post(urlEqualTo("/v1/checkouts"))
                .withHeader("Idempotency-Key", matching(".+"))
                .withHeader("Authorization", matching("Bearer .+"))
                .willReturn(aResponse().withStatus(201).withHeader("Content-Type", "application/json")
                        .withBody("{\"paymentId\":\"pay-1\",\"status\":\"PENDING\","
                                + "\"launchUrl\":\"https://pay.wave.com/x\",\"providerCode\":\"WAVE\","
                                + "\"providerRef\":\"cos-1\",\"amount\":10000,\"currency\":\"XOF\","
                                + "\"businessKey\":\"cmd-1\"}")));

        CheckoutResponse response = client.createCheckout(request());

        assertThat(response.paymentId()).isEqualTo("pay-1");
        assertThat(response.status()).isEqualTo(TransactionStatus.PENDING);
        assertThat(response.launchUrl()).isEqualTo("https://pay.wave.com/x");
    }

    @Test
    void shouldRetryOnServerErrorThenSucceed() {
        wireMock.stubFor(post(urlEqualTo("/v1/checkouts")).inScenario("retry")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("ok"));
        wireMock.stubFor(post(urlEqualTo("/v1/checkouts")).inScenario("retry")
                .whenScenarioStateIs("ok")
                .willReturn(aResponse().withStatus(201).withHeader("Content-Type", "application/json")
                        .withBody("{\"paymentId\":\"pay-2\",\"status\":\"PENDING\",\"providerCode\":\"WAVE\","
                                + "\"amount\":10000,\"currency\":\"XOF\",\"businessKey\":\"cmd-1\"}")));

        CheckoutResponse response = client.createCheckout(request());
        assertThat(response.paymentId()).isEqualTo("pay-2");
    }

    @Test
    void shouldGetBalance() {
        wireMock.stubFor(get(urlEqualTo("/v1/balance?provider=ORANGE_MONEY"))
                .withHeader("Authorization", matching("Bearer .+"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("{\"amount\":250000,\"currency\":\"XOF\",\"providerCode\":\"ORANGE_MONEY\"}")));

        Balance balance = client.getBalance(ProviderCode.ORANGE_MONEY);

        assertThat(balance.amount()).isEqualTo(250000);
        assertThat(balance.currency()).isEqualTo("XOF");
        assertThat(balance.providerCode()).isEqualTo(ProviderCode.ORANGE_MONEY);
    }

    @Test
    void shouldRefundWithGeneratedIdempotencyKey() {
        wireMock.stubFor(post(urlEqualTo("/v1/checkouts/pay-1/refund"))
                .withHeader("Idempotency-Key", matching(".+"))
                .withHeader("Authorization", matching("Bearer .+"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("{\"paymentId\":\"rfd-1\",\"status\":\"SUCCEEDED\",\"providerCode\":\"WAVE\","
                                + "\"providerRef\":\"cos-1\",\"amount\":10000,\"currency\":\"XOF\","
                                + "\"businessKey\":\"cmd-1\"}")));

        CheckoutResponse response = client.refund("pay-1");

        assertThat(response.paymentId()).isEqualTo("rfd-1");
        assertThat(response.status()).isEqualTo(TransactionStatus.SUCCEEDED);
    }

    @Test
    void shouldRequestPartialRefundViaPayout() {
        wireMock.stubFor(post(urlEqualTo("/v1/checkouts/pay-1/refund"))
                .withHeader("Idempotency-Key", matching(".+"))
                .withRequestBody(equalToJson("{\"amount\":4000,\"viaPayout\":true}"))
                .willReturn(aResponse().withStatus(200).withHeader("Content-Type", "application/json")
                        .withBody("{\"paymentId\":\"rfd-2\",\"status\":\"SUCCEEDED\",\"providerCode\":\"WAVE\","
                                + "\"providerRef\":\"pt-1\",\"amount\":4000,\"currency\":\"XOF\","
                                + "\"businessKey\":\"cmd-1\"}")));

        CheckoutResponse response = client.refund("pay-1", new RefundRequest(4000L, true));

        assertThat(response.paymentId()).isEqualTo("rfd-2");
        assertThat(response.amount()).isEqualTo(4000L);
    }

    @Test
    void shouldMapNormalizedErrorOnUnprocessable() {
        wireMock.stubFor(post(urlEqualTo("/v1/checkouts")).willReturn(aResponse()
                .withStatus(422).withHeader("Content-Type", "application/json")
                .withBody("{\"status\":422,\"code\":\"UNSUPPORTED_CAPABILITY\","
                        + "\"message\":\"refund non supporte\",\"retryable\":false}")));

        assertThatThrownBy(() -> client.createCheckout(request()))
                .isInstanceOf(PaymentClientException.class)
                .satisfies(e -> assertThat(((PaymentClientException) e).getCode())
                        .isEqualTo("UNSUPPORTED_CAPABILITY"));
    }
}
