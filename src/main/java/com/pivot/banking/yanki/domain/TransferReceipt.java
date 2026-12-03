package com.pivot.banking.yanki.domain;

import java.time.Instant;
import java.util.UUID;

/** Local receipt returned after a wallet transfer is committed. */
public record TransferReceipt(
    UUID walletId,
    String destinationPhoneNumber,
    Money amount,
    String description,
    String correlationId,
    Instant createdAt) {

  /** Creates a receipt after enforcing its identifiers and monetary fields. */
  public TransferReceipt {
    if (walletId == null
        || destinationPhoneNumber == null
        || destinationPhoneNumber.isBlank()
        || amount == null
        || amount.amount().signum() <= 0
        || createdAt == null) {
      throw new IllegalArgumentException("Transfer receipt fields do not satisfy the contract");
    }
  }
}
