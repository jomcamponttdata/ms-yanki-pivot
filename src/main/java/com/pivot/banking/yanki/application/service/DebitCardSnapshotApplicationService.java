package com.pivot.banking.yanki.application.service;

import com.pivot.banking.yanki.application.port.in.YankiUseCases.ApplyDebitCardSnapshot;
import com.pivot.banking.yanki.application.port.out.WalletRepositoryPort;
import com.pivot.banking.yanki.domain.DebitCardCreatedEvent;
import io.reactivex.rxjava3.core.Completable;
import org.springframework.stereotype.Service;

/** Applies consumed debit-card-created events to the local card read model. */
@Service
public class DebitCardSnapshotApplicationService implements ApplyDebitCardSnapshot {

  private final WalletRepositoryPort repository;

  /** Creates the service with the wallet repository that owns the card read model. */
  public DebitCardSnapshotApplicationService(WalletRepositoryPort repository) {
    this.repository = repository;
  }

  /** Stores a valid debit-card snapshot consumed from Kafka. */
  @Override
  public Completable apply(DebitCardCreatedEvent event) {
    if (event == null) {
      return Completable.error(
          new IllegalArgumentException("Debit card created event is required"));
    }
    try {
      return repository.saveCard(event.toSnapshot());
    } catch (RuntimeException failure) {
      return Completable.error(failure);
    }
  }
}
