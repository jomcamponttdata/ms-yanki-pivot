package com.pivot.banking.yanki.domain;

import java.util.UUID;

/** Kafka event published when a wallet is linked to a card's primary account. */
public record WalletAssociatedEvent(UUID walletId, UUID cardId, UUID accountId) {

  /** Creates an event after enforcing the wallet, card and primary account identifiers. */
  public WalletAssociatedEvent {
    if (walletId == null || cardId == null || accountId == null) {
      throw new IllegalArgumentException(
          "Wallet associated event fields do not satisfy the contract");
    }
  }
}
