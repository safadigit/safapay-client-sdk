package com.safadigit.payment.client.model;

/** Statut normalise (le produit ne raisonne que sur ces valeurs). */
public enum TransactionStatus {
    PENDING,
    SUCCEEDED,
    FAILED,
    EXPIRED,
    CANCELLED,
    REVERSED
}
