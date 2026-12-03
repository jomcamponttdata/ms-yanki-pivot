package com.pivot.banking.yanki.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pivot.banking.yanki.application.port.out.WalletRepositoryPort;
import com.pivot.banking.yanki.domain.DebitCardCreatedEvent;
import com.pivot.banking.yanki.domain.DebitCardSnapshot;
import io.reactivex.rxjava3.core.Completable;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DebitCardSnapshotApplicationServiceTest {

  @Mock private WalletRepositoryPort repository;

  private DebitCardSnapshotApplicationService service;

  @BeforeEach
  void setUp() {
    service = new DebitCardSnapshotApplicationService(repository);
  }

  @Test
  void storesValidConsumedDebitCardSnapshot() {
    // Arrange
    DebitCardCreatedEvent event = event(UUID.randomUUID());
    when(repository.saveCard(any(DebitCardSnapshot.class))).thenReturn(Completable.complete());

    // Act
    var result = service.apply(event);

    // Assert
    result.test().assertComplete();
    var captor = ArgumentCaptor.forClass(DebitCardSnapshot.class);
    verify(repository).saveCard(captor.capture());
    assertEquals(event.cardId(), captor.getValue().cardId());
    assertEquals(event.accountId(), captor.getValue().accountId());
    assertEquals(true, captor.getValue().primaryAccount());
  }

  @Test
  void rejectsNullOrIncompleteEventsWithoutPersisting() {
    // Arrange
    DebitCardCreatedEvent incomplete = event(null);

    // Act
    var nullResult = service.apply(null);
    var incompleteResult = service.apply(incomplete);

    // Assert
    nullResult.test().assertError(IllegalArgumentException.class);
    incompleteResult.test().assertError(IllegalArgumentException.class);
    verify(repository, never()).saveCard(any());
  }

  private DebitCardCreatedEvent event(UUID customerId) {
    return new DebitCardCreatedEvent(
        UUID.randomUUID(),
        customerId,
        UUID.randomUUID(),
        true,
        "****1234",
        "Test Holder",
        Instant.now());
  }
}
