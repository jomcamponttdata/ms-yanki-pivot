package com.pivot.banking.yanki.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Deserialization contract for the {@code banking.debit-card.created.v1} event.
 *
 * <p>The fields mirror the producer contract in debit-card-service exactly. Unknown fields are not
 * ignored, so a contract mismatch fails visibly.
 */
public record DebitCardCreatedEvent(
    UUID cardId,
    UUID customerId,
    UUID accountId,
    boolean primary,
    String cardNumber,
    String holderName,
    Instant createdAt) {

  /** Converts this event into the immutable local debit-card snapshot. */
  public DebitCardSnapshot toSnapshot() {
    if (cardId == null || customerId == null || accountId == null) {
      throw new IllegalArgumentException("Debit card created event is incomplete");
    }
    return new DebitCardSnapshot(cardId, customerId, accountId, primary);
  }
}
