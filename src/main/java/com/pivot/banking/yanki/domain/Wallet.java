package com.pivot.banking.yanki.domain;

import java.time.Instant;
import java.util.UUID;

/** Immutable Yanki wallet identified by its registered cell phone number. */
public record Wallet(
    UUID id,
    DocumentType documentType,
    String documentNumber,
    String phoneNumber,
    String imei,
    String email,
    Money balance,
    UUID cardId,
    UUID accountId,
    Instant createdAt,
    Long version) {

  /** Creates a wallet after enforcing its registration and association invariants. */
  public Wallet {
    if (id == null
        || documentType == null
        || documentNumber == null
        || documentNumber.isBlank()
        || phoneNumber == null
        || phoneNumber.isBlank()
        || imei == null
        || imei.isBlank()
        || email == null
        || !email.contains("@")
        || balance == null
        || balance.amount().signum() < 0
        || createdAt == null
        || (cardId == null) != (accountId == null)) {
      throw new IllegalArgumentException("Wallet fields do not satisfy the contract");
    }
  }

  /**
   * Creates an unlinked wallet with a zero persistence version marker. The null version tells
   * Spring Data to insert the row; the database assigns the initial version on insert.
   */
  public static Wallet create(
      UUID id,
      DocumentType documentType,
      String documentNumber,
      String phoneNumber,
      String imei,
      String email,
      Money initialBalance,
      Instant createdAt) {
    return new Wallet(
        id,
        documentType,
        documentNumber,
        phoneNumber,
        imei,
        email,
        initialBalance,
        null,
        null,
        createdAt,
        null);
  }

  /** Returns a copy linked to a debit card and its primary bank account. */
  public Wallet withCard(UUID newCardId, UUID newAccountId) {
    return new Wallet(
        id,
        documentType,
        documentNumber,
        phoneNumber,
        imei,
        email,
        balance,
        newCardId,
        newAccountId,
        createdAt,
        version);
  }
}
