package com.pivot.banking.yanki.infrastructure.adapter.out.event;

import com.pivot.banking.yanki.application.port.out.YankiEventPublisher;
import com.pivot.banking.yanki.domain.TransferRequestedEvent;
import com.pivot.banking.yanki.domain.WalletAssociatedEvent;
import com.pivot.banking.yanki.domain.WalletCreatedEvent;
import io.reactivex.rxjava3.core.Completable;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.stereotype.Component;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/** Publishes Yanki events through Spring Cloud Stream output bindings. */
@Component
public class StreamBridgeYankiEventPublisher implements YankiEventPublisher {

  /** Output binding for banking.yanki.wallet.created.v1. */
  public static final String WALLET_CREATED_BINDING = "walletCreatedOut-out-0";

  /** Output binding for banking.yanki.transfer-requested.v1. */
  public static final String TRANSFER_REQUESTED_BINDING = "transferRequestedOut-out-0";

  /** Output binding for banking.yanki.wallet-associated.v1. */
  public static final String WALLET_ASSOCIATED_BINDING = "walletAssociatedOut-out-0";

  private final StreamBridge streamBridge;

  /** Creates the publisher with the Spring Cloud Stream bridge. */
  public StreamBridgeYankiEventPublisher(StreamBridge streamBridge) {
    this.streamBridge = streamBridge;
  }

  /** Sends a wallet-created event to its configured Kafka destination. */
  @Override
  public Completable publishWalletCreated(WalletCreatedEvent event) {
    // StreamBridge.send() is synchronous: run it on the elastic scheduler.
    return RxJava3Adapter.monoToCompletable(
        Mono.fromRunnable(() -> streamBridge.send(WALLET_CREATED_BINDING, event))
            .subscribeOn(Schedulers.boundedElastic()));
  }

  /** Sends a transfer-requested event to its configured Kafka destination. */
  @Override
  public Completable publishTransferRequested(TransferRequestedEvent event) {
    return RxJava3Adapter.monoToCompletable(
        Mono.fromRunnable(() -> streamBridge.send(TRANSFER_REQUESTED_BINDING, event))
            .subscribeOn(Schedulers.boundedElastic()));
  }

  /** Sends a wallet-associated event with the primary account to its Kafka destination. */
  @Override
  public Completable publishWalletAssociated(WalletAssociatedEvent event) {
    return RxJava3Adapter.monoToCompletable(
        Mono.fromRunnable(() -> streamBridge.send(WALLET_ASSOCIATED_BINDING, event))
            .subscribeOn(Schedulers.boundedElastic()));
  }
}
