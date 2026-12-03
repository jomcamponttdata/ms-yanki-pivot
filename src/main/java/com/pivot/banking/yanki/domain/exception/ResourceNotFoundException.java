package com.pivot.banking.yanki.domain.exception;

/** Signals that a wallet or a consumed debit-card snapshot does not exist. */
public class ResourceNotFoundException extends RuntimeException {

  /** Creates the error with a descriptive message. */
  public ResourceNotFoundException(String message) {
    super(message);
  }
}
