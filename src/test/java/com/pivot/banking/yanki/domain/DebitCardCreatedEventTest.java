package com.pivot.banking.yanki.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests for the consumed debit-card-created event contract. */
class DebitCardCreatedEventTest {

  @Test
  void convertsEventToPrimaryCardSnapshot() {
    // Arrange
    DebitCardCreatedEvent event = event(true);

    // Act
    DebitCardSnapshot snapshot = event.toSnapshot();

    // Assert
    assertTrue(snapshot.primaryAccount());
    assertEquals(event.cardId(), snapshot.cardId());
    assertEquals(event.accountId(), snapshot.accountId());
  }

  @Test
  void treatsMissingPrimaryFlagAsNonPrimary() {
    // Arrange
    DebitCardCreatedEvent event = event(false);

    // Act
    DebitCardSnapshot snapshot = event.toSnapshot();

    // Assert
    assertFalse(snapshot.primaryAccount());
  }

  @Test
  void rejectsIncompleteEvent() {
    // Arrange
    DebitCardCreatedEvent event =
        new DebitCardCreatedEvent(null, UUID.randomUUID(), UUID.randomUUID(), true, "****1234", "Holder", Instant.now());

    // Act / Assert
    assertThrows(IllegalArgumentException.class, event::toSnapshot);
  }

  private DebitCardCreatedEvent event(boolean primary) {
    return new DebitCardCreatedEvent(
        UUID.randomUUID(),
        UUID.randomUUID(),
        UUID.randomUUID(),
        primary,
        "****1234",
        "Test Holder",
        Instant.now());
  }
}
