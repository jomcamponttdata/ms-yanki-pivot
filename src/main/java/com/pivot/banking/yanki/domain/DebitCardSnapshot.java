package com.pivot.banking.yanki.domain;

import java.util.UUID;

/** Local read model of a bank debit card consumed from Kafka. */
public record DebitCardSnapshot(
    UUID cardId, UUID customerId, UUID accountId, boolean primaryAccount) {

  /** Creates a snapshot after enforcing its identity invariants. */
  public DebitCardSnapshot {
    if (cardId == null || customerId == null || accountId == null) {
      throw new IllegalArgumentException("Debit card snapshot fields do not satisfy the contract");
    }
  }
}
