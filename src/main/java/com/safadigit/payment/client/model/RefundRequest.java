package com.safadigit.payment.client.model;

/**
 * Demande de remboursement (corps optionnel). {@code amount} absent ({@code null}) = remboursement du
 * restant total ; un montant inferieur = remboursement partiel. {@code viaPayout} (defaut false) demande
 * un remboursement par versement vers le payeur plutot que par refund natif — seule voie pour le partiel
 * Wave ou tout remboursement Orange Money (necessite le numero du payeur cote service).
 */
public record RefundRequest(
        Long amount,
        Boolean viaPayout) {

    /** Remboursement partiel (ou total si {@code amount} null) par refund natif. */
    public RefundRequest(Long amount) {
        this(amount, null);
    }
}
