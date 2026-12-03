package com.pivot.banking.yanki.infrastructure.adapter.in;

import com.pivot.banking.yanki.application.port.in.YankiUseCases.ApplyDebitCardSnapshot;
import com.pivot.banking.yanki.domain.DebitCardCreatedEvent;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Consumes banking.debit-card.created.v1 to build the local debit-card read model. */
@Configuration
public class DebitCardCreatedConsumer {

  private static final Logger LOGGER = LoggerFactory.getLogger(DebitCardCreatedConsumer.class);

  /**
   * Returns the reactive consumer bound to the debit-card-created topic.
   *
   * <p>The documented {@code Function<Flux<T>, Mono<Void>>} form with {@code then()} lets Spring
   * Cloud Stream subscribe to the returned publisher, avoiding manual subscriptions.
   */
  @Bean
  public Function<Flux<DebitCardCreatedEvent>, Mono<Void>> debitCardIn(
      ApplyDebitCardSnapshot applyDebitCardSnapshot) {
    return events ->
        events
            .concatMap(
                event -> {
                  LOGGER.info("Consumed debit card created event {}", event.cardId());
                  return RxJava3Adapter.completableToMono(applyDebitCardSnapshot.apply(event))
                      .onErrorResume(
                          failure -> {
                            LOGGER.error("Could not apply debit card created event", failure);
                            return Mono.empty();
                          });
                })
            .then();
  }
}
