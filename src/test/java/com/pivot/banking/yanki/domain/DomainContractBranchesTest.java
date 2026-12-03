package com.pivot.banking.yanki.domain;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Covers every validation branch of the domain events, receipts and aggregate. */
class DomainContractBranchesTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void walletCreatedEventRejectsEveryInvalidField() {
    assertThrows(IllegalArgumentException.class, () -> created(null));
    assertThrows(IllegalArgumentException.class, () -> createdWithDocumentType(null));
    assertThrows(IllegalArgumentException.class, () -> createdWithDocumentNumber(null));
    assertThrows(IllegalArgumentException.class, () -> createdWithDocumentNumber(" "));
    assertThrows(IllegalArgumentException.class, () -> createdWithPhone(null));
    assertThrows(IllegalArgumentException.class, () -> createdWithPhone(" "));
    assertThrows(IllegalArgumentException.class, () -> createdWithImei(null));
    assertThrows(IllegalArgumentException.class, () -> createdWithImei(" "));
    assertThrows(IllegalArgumentException.class, () -> createdWithEmail(null));
    assertThrows(IllegalArgumentException.class, () -> createdWithEmail(" "));
    assertThrows(IllegalArgumentException.class, () -> createdWithBalance(null));
    assertThrows(IllegalArgumentException.class, () -> createdWithBalance(new BigDecimal("-1.00")));
    assertThrows(IllegalArgumentException.class, () -> createdWithCurrency(null));
    assertThrows(IllegalArgumentException.class, () -> createdWithCurrency("pen"));
    assertThrows(IllegalArgumentException.class, () -> createdWithCreatedAt(null));
  }

  @Test
  void transferRequestedEventRejectsEveryInvalidField() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                null, UUID.randomUUID(), "51912345678", BigDecimal.ONE, "PEN", null, "c"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                UUID.randomUUID(), null, "51912345678", BigDecimal.ONE, "PEN", null, "c"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                UUID.randomUUID(), UUID.randomUUID(), null, BigDecimal.ONE, "PEN", null, "c"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                UUID.randomUUID(), UUID.randomUUID(), " ", BigDecimal.ONE, "PEN", null, "c"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                UUID.randomUUID(), UUID.randomUUID(), "51912345678", null, "PEN", null, "c"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                UUID.randomUUID(), UUID.randomUUID(), "51912345678", BigDecimal.ZERO, "PEN", null, "c"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                UUID.randomUUID(), UUID.randomUUID(), "51912345678", BigDecimal.ONE, null, null, "c"));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferRequestedEvent(
                UUID.randomUUID(), UUID.randomUUID(), "51912345678", BigDecimal.ONE, "pen", null, "c"));
  }

  @Test
  void transferReceiptRejectsEveryInvalidField() {
    assertThrows(IllegalArgumentException.class, () -> receipt(null, "51912345678", NOW));
    assertThrows(IllegalArgumentException.class, () -> receipt(UUID.randomUUID(), null, NOW));
    assertThrows(IllegalArgumentException.class, () -> receipt(UUID.randomUUID(), " ", NOW));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferReceipt(
                UUID.randomUUID(), "51912345678", null, null, "c", NOW));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new TransferReceipt(
                UUID.randomUUID(),
                "51912345678",
                new Money(BigDecimal.ZERO, "PEN"),
                null,
                "c",
                NOW));
    assertThrows(
        IllegalArgumentException.class,
        () -> receipt(UUID.randomUUID(), "51912345678", null));
  }

  @Test
  void identifiersRejectEveryNullCombination() {
    UUID id = UUID.randomUUID();
    assertThrows(IllegalArgumentException.class, () -> new WalletAssociatedEvent(null, id, id));
    assertThrows(IllegalArgumentException.class, () -> new WalletAssociatedEvent(id, null, id));
    assertThrows(IllegalArgumentException.class, () -> new WalletAssociatedEvent(id, id, null));
    assertThrows(
        IllegalArgumentException.class,
        () -> new DebitCardSnapshot(null, id, id, true));
    assertThrows(
        IllegalArgumentException.class,
        () -> new DebitCardSnapshot(id, null, id, true));
    assertThrows(
        IllegalArgumentException.class,
        () -> new DebitCardSnapshot(id, id, null, true));
    assertThrows(IllegalArgumentException.class, () -> new Money(BigDecimal.ONE, null));
  }

  @Test
  void walletRejectsEveryInvalidField() {
    assertThrows(IllegalArgumentException.class, () -> wallet(null));
    assertThrows(IllegalArgumentException.class, () -> walletWith("documentType", null));
    assertThrows(IllegalArgumentException.class, () -> walletWith("documentNumber", null));
    assertThrows(IllegalArgumentException.class, () -> walletWith("documentNumber", " "));
    assertThrows(IllegalArgumentException.class, () -> walletWith("phoneNumber", null));
    assertThrows(IllegalArgumentException.class, () -> walletWith("phoneNumber", " "));
    assertThrows(IllegalArgumentException.class, () -> walletWith("imei", null));
    assertThrows(IllegalArgumentException.class, () -> walletWith("imei", " "));
    assertThrows(IllegalArgumentException.class, () -> walletWith("email", null));
    assertThrows(IllegalArgumentException.class, () -> walletWith("email", "bad-email"));
    assertThrows(IllegalArgumentException.class, () -> walletWith("balance", null));
    assertThrows(
        IllegalArgumentException.class,
        () -> walletWith("balance", new Money(new BigDecimal("-1.00"), "PEN")));
    assertThrows(IllegalArgumentException.class, () -> walletWith("createdAt", null));
    assertThrows(
        IllegalArgumentException.class,
        () -> walletWith("cardId", UUID.randomUUID()));
  }

  @Test
  void debitCardCreatedEventRejectsIncompleteIdentifiers() {
    UUID id = UUID.randomUUID();
    assertThrows(
        IllegalArgumentException.class,
        () -> new DebitCardCreatedEvent(id, null, id, true, "**** 1111", "Holder", NOW).toSnapshot());
    assertThrows(
        IllegalArgumentException.class,
        () -> new DebitCardCreatedEvent(id, id, null, true, "**** 1111", "Holder", NOW).toSnapshot());
  }

  private WalletCreatedEvent created(UUID walletId) {
    return new WalletCreatedEvent(
        walletId, DocumentType.DNI, "12345678", "51987654321", "imei", "a@b.com",
        BigDecimal.ZERO, "PEN", NOW);
  }

  private WalletCreatedEvent createdWithDocumentType(DocumentType value) {
    return new WalletCreatedEvent(
        UUID.randomUUID(), value, "12345678", "51987654321", "imei", "a@b.com",
        BigDecimal.ZERO, "PEN", NOW);
  }

  private WalletCreatedEvent createdWithDocumentNumber(String value) {
    return new WalletCreatedEvent(
        UUID.randomUUID(), DocumentType.DNI, value, "51987654321", "imei", "a@b.com",
        BigDecimal.ZERO, "PEN", NOW);
  }

  private WalletCreatedEvent createdWithPhone(String value) {
    return new WalletCreatedEvent(
        UUID.randomUUID(), DocumentType.DNI, "12345678", value, "imei", "a@b.com",
        BigDecimal.ZERO, "PEN", NOW);
  }

  private WalletCreatedEvent createdWithImei(String value) {
    return new WalletCreatedEvent(
        UUID.randomUUID(), DocumentType.DNI, "12345678", "51987654321", value, "a@b.com",
        BigDecimal.ZERO, "PEN", NOW);
  }

  private WalletCreatedEvent createdWithEmail(String value) {
    return new WalletCreatedEvent(
        UUID.randomUUID(), DocumentType.DNI, "12345678", "51987654321", "imei", value,
        BigDecimal.ZERO, "PEN", NOW);
  }

  private WalletCreatedEvent createdWithBalance(BigDecimal value) {
    return new WalletCreatedEvent(
        UUID.randomUUID(), DocumentType.DNI, "12345678", "51987654321", "imei", "a@b.com",
        value, "PEN", NOW);
  }

  private WalletCreatedEvent createdWithCurrency(String value) {
    return new WalletCreatedEvent(
        UUID.randomUUID(), DocumentType.DNI, "12345678", "51987654321", "imei", "a@b.com",
        BigDecimal.ZERO, value, NOW);
  }

  private WalletCreatedEvent createdWithCreatedAt(Instant value) {
    return new WalletCreatedEvent(
        UUID.randomUUID(), DocumentType.DNI, "12345678", "51987654321", "imei", "a@b.com",
        BigDecimal.ZERO, "PEN", value);
  }

  private TransferReceipt receipt(UUID walletId, String phone, Instant createdAt) {
    return new TransferReceipt(
        walletId, phone, new Money(BigDecimal.ONE, "PEN"), null, "c", createdAt);
  }

  private Wallet wallet(UUID id) {
    return new Wallet(
        id, DocumentType.DNI, "12345678", "51987654321", "imei", "a@b.com",
        new Money(BigDecimal.ZERO, "PEN"), null, null, NOW, 0L);
  }

  private Wallet walletWith(String field, Object value) {
    UUID id = UUID.randomUUID();
    DocumentType type = "documentType".equals(field) ? (DocumentType) value : DocumentType.DNI;
    String document = "documentNumber".equals(field) ? (String) value : "12345678";
    String phone = "phoneNumber".equals(field) ? (String) value : "51987654321";
    String imei = "imei".equals(field) ? (String) value : "imei";
    String email = "email".equals(field) ? (String) value : "a@b.com";
    Money balance =
        "balance".equals(field)
            ? (Money) value
            : new Money(BigDecimal.ZERO, "PEN");
    Instant createdAt = "createdAt".equals(field) ? (Instant) value : NOW;
    UUID cardId = "cardId".equals(field) ? (UUID) value : null;
    return new Wallet(
        id, type, document, phone, imei, email, balance, cardId, null, createdAt, 0L);
  }
}
