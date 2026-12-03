package com.pivot.banking.yanki.application.port.out;

import com.pivot.banking.yanki.domain.TransferRequestedEvent;
import com.pivot.banking.yanki.domain.WalletAssociatedEvent;
import com.pivot.banking.yanki.domain.WalletCreatedEvent;
import io.reactivex.rxjava3.core.Completable;

/** Publishes Yanki domain events to Kafka. */
public interface YankiEventPublisher {

  /** Publishes a wallet-created event. */
  Completable publishWalletCreated(WalletCreatedEvent event);

  /** Publishes a transfer-requested event after the local transaction commits. */
  Completable publishTransferRequested(TransferRequestedEvent event);

  /** Publishes a wallet-associated event with the primary account to be credited. */
  Completable publishWalletAssociated(WalletAssociatedEvent event);
}
