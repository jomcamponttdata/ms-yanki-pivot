package com.pivot.banking.yanki.infrastructure.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.pivot.banking.yanki.domain.exception.BusinessRuleViolationException;
import com.pivot.banking.yanki.domain.exception.ConcurrentModificationException;
import com.pivot.banking.yanki.domain.exception.ResourceNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests for RFC 7807 error mapping. */
class YankiExceptionHandlerTest {

  private final YankiExceptionHandler handler = new YankiExceptionHandler();

  @Test
  void mapsNotFoundConflictAndBusinessRuleToExpectedStatuses() {
    assertEquals(
        404, handler.notFound(new ResourceNotFoundException("missing")).getStatusCode().value());
    assertEquals(
        409,
        handler
            .conflict(new ConcurrentModificationException(UUID.randomUUID()))
            .getStatusCode()
            .value());
    var business =
        handler.businessRule(new BusinessRuleViolationException("Insufficient wallet balance"));

    assertEquals(422, business.getStatusCode().value());
    assertEquals("Insufficient wallet balance", business.getBody().getDetail());
  }
}
