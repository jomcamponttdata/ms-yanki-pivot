package com.pivot.banking.yanki.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests for the immutable wallet aggregate. */
class WalletTest {

  @Test
  void createsWalletWithZeroBalanceAndNoCard() {
    Wallet wallet = wallet(null, null);

    assertEquals(DocumentType.DNI, wallet.documentType());
    assertEquals(new BigDecimal("0.00"), wallet.balance().amount());
    assertNull(wallet.cardId());
    assertNull(wallet.accountId());
  }

  @Test
  void factoryCreatesUnlinkedUnversionedWalletForInsert() {
    Wallet created =
        Wallet.create(
            UUID.randomUUID(),
            DocumentType.DNI,
            "12345678",
            "51987654321",
            "490154203237518",
            "user@example.com",
            new Money(BigDecimal.ZERO, "PEN"),
            Instant.parse("2026-01-01T00:00:00Z"));

    assertNull(created.version());
    assertNull(created.cardId());
    assertNull(created.accountId());
  }

  @Test
  void rejectsInvalidRegistrationAndAssociationData() {
    assertThrows(IllegalArgumentException.class, () -> walletWithPhone(" "));
    assertThrows(IllegalArgumentException.class, () -> walletWithEmail("not-an-email"));
    assertThrows(IllegalArgumentException.class, () -> walletWithBalance("-1.00"));
    assertThrows(
        IllegalArgumentException.class,
        () -> wallet(UUID.randomUUID(), null).withCard(null, UUID.randomUUID()));
  }

  @Test
  void createsLinkedCopyKeepingTheOriginalUnchanged() {
    UUID cardId = UUID.randomUUID();
    UUID accountId = UUID.randomUUID();
    Wallet original = wallet(null, null);

    Wallet linked = original.withCard(cardId, accountId);

    assertNull(original.cardId());
    assertEquals(cardId, linked.cardId());
    assertEquals(accountId, linked.accountId());
    assertEquals(original.id(), linked.id());
    assertEquals(original.version(), linked.version());
  }

  private Wallet wallet(UUID cardId, UUID accountId) {
    return new Wallet(
        UUID.randomUUID(),
        DocumentType.DNI,
        "12345678",
        "51987654321",
        "490154203237518",
        "user@example.com",
        new Money(new BigDecimal("0.00"), "PEN"),
        cardId,
        accountId,
        Instant.parse("2026-01-01T00:00:00Z"),
        0L);
  }

  private Wallet walletWithPhone(String phoneNumber) {
    return new Wallet(
        UUID.randomUUID(),
        DocumentType.DNI,
        "12345678",
        phoneNumber,
        "490154203237518",
        "user@example.com",
        new Money(new BigDecimal("0.00"), "PEN"),
        null,
        null,
        Instant.parse("2026-01-01T00:00:00Z"),
        0L);
  }

  private Wallet walletWithEmail(String email) {
    return new Wallet(
        UUID.randomUUID(),
        DocumentType.DNI,
        "12345678",
        "51987654321",
        "490154203237518",
        email,
        new Money(new BigDecimal("0.00"), "PEN"),
        null,
        null,
        Instant.parse("2026-01-01T00:00:00Z"),
        0L);
  }

  private Wallet walletWithBalance(String amount) {
    return new Wallet(
        UUID.randomUUID(),
        DocumentType.DNI,
        "12345678",
        "51987654321",
        "490154203237518",
        "user@example.com",
        new Money(new BigDecimal(amount), "PEN"),
        null,
        null,
        Instant.parse("2026-01-01T00:00:00Z"),
        0L);
  }
}
