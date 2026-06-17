package com.safadigit.payment.client;

/** Erreur normalisee renvoyee par l'API SafaPay. */
public class PaymentClientException extends RuntimeException {

    private final int status;
    private final String code;
    private final boolean retryable;

    public PaymentClientException(int status, String code, String message, boolean retryable) {
        super(message);
        this.status = status;
        this.code = code;
        this.retryable = retryable;
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
