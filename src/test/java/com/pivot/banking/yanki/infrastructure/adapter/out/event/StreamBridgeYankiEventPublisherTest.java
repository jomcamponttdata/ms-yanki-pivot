package com.pivot.banking.yanki.infrastructure.adapter.out.event;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.pivot.banking.yanki.domain.TransferRequestedEvent;
import com.pivot.banking.yanki.domain.WalletAssociatedEvent;
import com.pivot.banking.yanki.domain.WalletCreatedEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.stream.function.StreamBridge;

@ExtendWith(MockitoExtension.class)
class StreamBridgeYankiEventPublisherTest {

  @Mock private StreamBridge streamBridge;

  private StreamBridgeYankiEventPublisher publisher;

  @BeforeEach
  void setUp() {
    publisher = new StreamBridgeYankiEventPublisher(streamBridge);
  }

  @Test
  void publishesAllThreeYankiEvents() {
    WalletCreatedEvent created = created();
    TransferRequestedEvent transfer = transfer();
    WalletAssociatedEvent associated = associated();

    publisher.publishWalletCreated(created).test().awaitDone(5, TimeUnit.SECONDS).assertComplete();
    publisher.publishTransferRequested(transfer).test().awaitDone(5, TimeUnit.SECONDS).assertComplete();
    publisher.publishWalletAssociated(associated).test().awaitDone(5, TimeUnit.SECONDS).assertComplete();

    verify(streamBridge).send(eq("walletCreatedOut-out-0"), eq(created));
    verify(streamBridge).send(eq("transferRequestedOut-out-0"), eq(transfer));
    verify(streamBridge).send(eq("walletAssociatedOut-out-0"), eq(associated));
  }

  @Test
  void propagatesSendFailures() {
    // Arrange
    WalletAssociatedEvent event = associated();
    doThrow(new IllegalStateException("broker down"))
        .when(streamBridge)
        .send(eq("walletAssociatedOut-out-0"), eq(event));

    // Act
    var result = publisher.publishWalletAssociated(event);

    // Assert
    result.test().awaitDone(5, TimeUnit.SECONDS).assertError(IllegalStateException.class);
  }

  private WalletCreatedEvent created() {
    return new WalletCreatedEvent(
        UUID.randomUUID(),
        com.pivot.banking.yanki.domain.DocumentType.DNI,
        "12345678",
        "51987654321",
        "490154203237518",
        "user@example.com",
        BigDecimal.ZERO,
        "PEN",
        Instant.now());
  }

  private TransferRequestedEvent transfer() {
    return new TransferRequestedEvent(
        UUID.randomUUID(),
        UUID.randomUUID(),
        "51912345678",
        new BigDecimal("25.50"),
        "PEN",
        "Gift",
        "corr-1");
  }

  private WalletAssociatedEvent associated() {
    return new WalletAssociatedEvent(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
  }
}
