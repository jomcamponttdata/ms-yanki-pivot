package com.pivot.banking.yanki.domain;

import java.math.BigDecimal;
import java.util.UUID;

/** Kafka event published after a phone-to-phone wallet transfer commits locally. */
public record TransferRequestedEvent(
    UUID walletId,
    UUID destinationWalletId,
    String destinationPhoneNumber,
    BigDecimal amount,
    String currency,
    String description,
    String correlationId) {

  /** Creates an event after enforcing the required identifiers and monetary fields. */
  public TransferRequestedEvent {
    if (walletId == null
        || destinationWalletId == null
        || destinationPhoneNumber == null
        || destinationPhoneNumber.isBlank()
        || amount == null
        || amount.signum() <= 0
        || currency == null
        || !currency.matches("[A-Z]{3}")) {
      throw new IllegalArgumentException("Transfer event fields do not satisfy the contract");
    }
  }
}
