# Changelog

Tous les changements notables de ce projet sont documentés dans ce fichier.

Le format est basé sur [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/),
et ce projet adhère au [Semantic Versioning](https://semver.org/lang/fr/).

## [Unreleased]

### Added
- PaymentClient: remboursement partiel et remboursement par versement (`viaPayout`) via le nouveau record `RefundRequest` (amount optionnel = total/partiel ; viaPayout = seule voie pour le partiel Wave ou tout remboursement Orange Money)
- PaymentClient: surcharges `refund(paymentId, request)` et `refund(paymentId, request, idempotencyKey)` permettant montant partiel et clé d'idempotence explicite (rejeu = même remboursement, zéro doublon)

### Changed
- PaymentClient: `refund(paymentId)` délègue désormais aux nouvelles surcharges avec génération automatique de la clé d'idempotence (comportement inchangé pour l'appelant)
