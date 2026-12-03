package com.pivot.banking.yanki.infrastructure.adapter.in;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pivot.banking.yanki.application.port.in.YankiUseCases.ApplyDebitCardSnapshot;
import com.pivot.banking.yanki.domain.DebitCardCreatedEvent;
import io.reactivex.rxjava3.core.Completable;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class DebitCardCreatedConsumerTest {

  @Mock private ApplyDebitCardSnapshot applyDebitCardSnapshot;

  @Test
  void appliesEachConsumedEvent() {
    // Arrange
    when(applyDebitCardSnapshot.apply(any(DebitCardCreatedEvent.class)))
        .thenReturn(Completable.complete());
    var consumer = new DebitCardCreatedConsumer().debitCardIn(applyDebitCardSnapshot);
    var event = event();

    // Act
    var result = consumer.apply(Flux.just(event));

    // Assert
    StepVerifier.create(result).verifyComplete();
    verify(applyDebitCardSnapshot).apply(event);
  }

  @Test
  void continuesAfterFailedEvent() {
    // Arrange
    when(applyDebitCardSnapshot.apply(any(DebitCardCreatedEvent.class)))
        .thenReturn(Completable.error(new IllegalStateException("invalid event")));
    var consumer = new DebitCardCreatedConsumer().debitCardIn(applyDebitCardSnapshot);

    // Act
    var result = consumer.apply(Flux.just(event(), event()));

    // Assert
    StepVerifier.create(result).verifyComplete();
    verify(applyDebitCardSnapshot, times(2)).apply(any(DebitCardCreatedEvent.class));
  }

  private DebitCardCreatedEvent event() {
    return new DebitCardCreatedEvent(
        UUID.randomUUID(),
        UUID.randomUUID(),
        UUID.randomUUID(),
        true,
        "****1234",
        "Test Holder",
        Instant.now());
  }
}
