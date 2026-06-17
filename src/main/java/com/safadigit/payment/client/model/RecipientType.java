package com.safadigit.payment.client.model;

/**
 * Type d'identifiant du beneficiaire d'un versement, choisi par l'appelant.
 * {@code MSISDN} = numero de telephone (compte mobile money) ; {@code CODE} = code marchand.
 * Pertinent pour Orange Money ; ignore par Wave (toujours un MSISDN).
 */
public enum RecipientType {
    MSISDN,
    CODE
}
