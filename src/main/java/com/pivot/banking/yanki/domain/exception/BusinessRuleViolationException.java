package com.pivot.banking.yanki.domain.exception;

/** Signals that a wallet operation violates a domain business rule. */
public class BusinessRuleViolationException extends RuntimeException {

  /** Creates the violation with a descriptive message. */
  public BusinessRuleViolationException(String message) {
    super(message);
  }
}
