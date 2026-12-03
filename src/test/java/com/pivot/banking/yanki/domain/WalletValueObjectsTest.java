package com.pivot.banking.yanki.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests for domain events, receipts and the consumed card snapshot. */
class WalletValueObjectsTest {

  @Test
  void validatesWalletCreatedEvent() {
    WalletCreatedEvent event =
        new WalletCreatedEvent(
            UUID.randomUUID(),
            DocumentType.CEX,
            "12345678",
            "51987654321",
            "490154203237518",
            "user@example.com",
            BigDecimal.ZERO,
            "PEN",
            Instant.now());

    assertEquals(DocumentType.CEX, event.documentType());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new WalletCreatedEvent(
                null,
                DocumentType.CEX,
                "12345678",
                "51987654321",
                "490154203237518",
                "user@example.com",
                BigDecimal.ZERO,
                "PEN",
                Instant.now()));
  }

  @Test
  void validatesTransferEventAndReceipt() {
    UUID walletId = UUID.randomUUID();
    TransferRequestedEvent event =
        new TransferRequestedEvent(
            walletId,
            UUID.randomUUID(),
            "51912345678",
            new BigDecimal("25.50"),
            "PEN",
            "Gift",
            "corr-1");
    TransferReceipt receipt =
        new TransferReceipt(
            walletId,
            "51912345678",
            new Money(new BigDecimal("25.50"), "PEN"),
            "Gift",
            "corr-1",
            Instant.now());

    assertEquals(walletId, event.walletId());
    assertEquals("corr-1", receipt.correlationId());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                walletId,
                UUID.randomUUID(),
                "51912345678",
                BigDecimal.ZERO,
                "PEN",
                "Gift",
                "corr-1"));
  }

  @Test
  void validatesWalletAssociatedEventAndCardSnapshot() {
    UUID walletId = UUID.randomUUID();
    UUID cardId = UUID.randomUUID();
    UUID accountId = UUID.randomUUID();
    WalletAssociatedEvent event = new WalletAssociatedEvent(walletId, cardId, accountId);
    DebitCardSnapshot snapshot =
        new DebitCardSnapshot(cardId, UUID.randomUUID(), accountId, true);

    assertEquals(accountId, event.accountId());
    assertEquals(cardId, snapshot.cardId());
    assertThrows(IllegalArgumentException.class, () -> new WalletAssociatedEvent(null, cardId, accountId));
    assertThrows(
        IllegalArgumentException.class,
        () -> new DebitCardSnapshot(null, UUID.randomUUID(), accountId, true));
  }
}
