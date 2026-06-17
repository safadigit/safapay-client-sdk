# SafaPay Client SDK

SDK client mince (Spring Boot starter) pour consommer l'API produit SafaPay depuis un produit
SafaDigit. **Aucun secret provider** : le SDK ne connait que l'API SafaPay.

## Dependance

```xml
<dependency>
    <groupId>com.safadigit</groupId>
    <artifactId>payment-client-sdk</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Configuration (`application.yml`)

```yaml
safapay:
  client:
    base-url: https://pay.safadigit.com
    token-url: https://keycloak/realms/safapay/protocol/openid-connect/token
    client-id: ${SAFAPAY_CLIENT_ID}
    client-secret: ${SAFAPAY_CLIENT_SECRET}
    webhook-secret: ${SAFAPAY_WEBHOOK_SECRET}
    max-retries: 3
    retry-backoff-ms: 300
```

L'auto-configuration s'active des que `safapay.client.base-url` est defini et expose deux beans :
`PaymentClient` et `WebhookVerifier`.

## Usage

```java
@RequiredArgsConstructor
class OrderService {
    private final PaymentClient payment;

    void pay(Order order) {
        var res = payment.createCheckout(new CheckoutRequest(
                ProviderCode.WAVE, order.amount(), "XOF", order.id(),
                "https://shop/ok", "https://shop/ko", null));
        order.setLaunchUrl(res.launchUrl());   // rediriger l'utilisateur
    }
}
```

- `Idempotency-Key` est genere automatiquement (surcharge possible) ; un rejeu ne cree pas de doublon.
- Le token Keycloak `client_credentials` est obtenu et mis en cache (refresh automatique).
- Les erreurs transitoires (5xx/429) sont reessayees avec backoff ; les autres sont traduites en
  `PaymentClientException` `{status, code, message, retryable}`.

## Reception des webhooks

```java
@PostMapping("/payments/webhook")
ResponseEntity<Void> onEvent(@RequestBody String rawBody,
                             @RequestHeader("X-SafaPay-Signature") String signature) {
    if (!webhookVerifier.verify(rawBody, signature)) {
        return ResponseEntity.status(401).build();
    }
    PaymentEvent event = webhookVerifier.parse(rawBody);
    // dedupliquer sur event.eventId(), puis traiter
    return ResponseEntity.ok().build();
}
```

> `getBalance(...)` cible `/v1/balance` (endpoint service a finaliser).
