package com.pivot.banking.yanki.domain.exception;

import java.util.UUID;

/** Signals that a wallet was modified concurrently and the operation must be retried. */
public class ConcurrentModificationException extends RuntimeException {

  /** Creates the error for the wallet that could not be updated safely. */
  public ConcurrentModificationException(UUID walletId) {
    super("Wallet was modified concurrently: " + walletId);
  }
}
