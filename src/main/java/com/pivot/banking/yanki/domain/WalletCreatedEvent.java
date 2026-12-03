package com.pivot.banking.yanki.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Kafka event published when a Yanki wallet is registered. */
public record WalletCreatedEvent(
    UUID walletId,
    DocumentType documentType,
    String documentNumber,
    String phoneNumber,
    String imei,
    String email,
    BigDecimal balance,
    String currency,
    Instant createdAt) {

  /** Creates an event after enforcing the required identifiers and registration fields. */
  public WalletCreatedEvent {
    if (walletId == null
        || documentType == null
        || documentNumber == null
        || documentNumber.isBlank()
        || phoneNumber == null
        || phoneNumber.isBlank()
        || imei == null
        || imei.isBlank()
        || email == null
        || email.isBlank()
        || balance == null
        || balance.signum() < 0
        || currency == null
        || !currency.matches("[A-Z]{3}")
        || createdAt == null) {
      throw new IllegalArgumentException("Wallet created event fields do not satisfy the contract");
    }
  }
}
