package com.pivot.banking.yanki.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Unit tests for the monetary value object. */
class MoneyTest {

  @Test
  void coversAndSubtractsAmountsInTheSameCurrency() {
    Money balance = new Money(new BigDecimal("100.00"), "PEN");
    Money cost = new Money(new BigDecimal("25.50"), "PEN");

    assertTrue(balance.covers(cost));
    assertEquals(new BigDecimal("74.50"), balance.subtract(cost).amount());
    assertEquals("PEN", balance.subtract(cost).currency());
  }

  @Test
  void rejectsAmountSmallerThanTheRequestedOne() {
    Money balance = new Money(new BigDecimal("10.00"), "PEN");

    assertFalse(balance.covers(new Money(new BigDecimal("25.50"), "PEN")));
  }

  @Test
  void rejectsMixedCurrenciesAndInvalidMonetaryValues() {
    Money balance = new Money(new BigDecimal("100.00"), "PEN");

    assertThrows(
        IllegalArgumentException.class,
        () -> balance.covers(new Money(new BigDecimal("1.00"), "USD")));
    assertThrows(
        IllegalArgumentException.class, () -> new Money(new BigDecimal("1.001"), "PEN"));
    assertThrows(
        IllegalArgumentException.class, () -> new Money(new BigDecimal("1.00"), "pen"));
    assertThrows(IllegalArgumentException.class, () -> new Money(null, "PEN"));
  }
}
