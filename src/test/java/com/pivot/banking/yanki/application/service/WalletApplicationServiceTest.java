package com.pivot.banking.yanki.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pivot.banking.yanki.application.port.in.YankiUseCases.AssociateDebitCardCommand;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.CreateWalletCommand;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.TransferCommand;
import com.pivot.banking.yanki.application.port.out.WalletPhoneCachePort;
import com.pivot.banking.yanki.application.port.out.WalletRepositoryPort;
import com.pivot.banking.yanki.application.port.out.YankiEventPublisher;
import com.pivot.banking.yanki.domain.DebitCardSnapshot;
import com.pivot.banking.yanki.domain.DocumentType;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.TransferRequestedEvent;
import com.pivot.banking.yanki.domain.Wallet;
import com.pivot.banking.yanki.domain.WalletAssociatedEvent;
import com.pivot.banking.yanki.domain.WalletCreatedEvent;
import com.pivot.banking.yanki.domain.exception.BusinessRuleViolationException;
import com.pivot.banking.yanki.domain.exception.ResourceNotFoundException;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WalletApplicationServiceTest {

  @Mock private WalletRepositoryPort repository;
  @Mock private WalletPhoneCachePort phoneCache;
  @Mock private YankiEventPublisher publisher;

  private WalletApplicationService service;

  @BeforeEach
  void setUp() {
    service = new WalletApplicationService(repository, phoneCache, publisher, "PEN");
  }

  @Test
  void registersWalletCachesPhoneAndPublishesCreatedEvent() {
    // Arrange
    when(repository.save(any(Wallet.class)))
        .thenAnswer(invocation -> Single.just(invocation.getArgument(0)));
    when(phoneCache.put(anyString(), any(UUID.class))).thenReturn(Completable.complete());
    when(publisher.publishWalletCreated(any(WalletCreatedEvent.class)))
        .thenReturn(Completable.complete());

    // Act
    var result = service.create(createCommand());

    // Assert
    result
        .test()
        .assertValue(
            wallet -> {
              assertNull(wallet.cardId());
              assertEquals("51987654321", wallet.phoneNumber());
              assertEquals(new BigDecimal("0.00"), wallet.balance().amount());
              return true;
            })
        .assertComplete();
    var event = ArgumentCaptor.forClass(WalletCreatedEvent.class);
    verify(publisher).publishWalletCreated(event.capture());
    assertEquals("51987654321", event.getValue().phoneNumber());
    assertEquals("PEN", event.getValue().currency());
  }

  @Test
  void rejectsIncompleteRegistration() {
    // Act
    var result =
        service.create(
            new CreateWalletCommand(
                DocumentType.DNI, "", "51987654321", "imei", "user@example.com", "corr-1"));

    // Assert
    result.test().assertError(BusinessRuleViolationException.class);
    verify(repository, never()).save(any());
    verify(publisher, never()).publishWalletCreated(any());
  }

  @Test
  void resolvesWalletFromPhoneCacheWithoutDatabasePhoneLookup() {
    // Arrange
    Wallet existing = wallet("51987654321", "100.00", "PEN");
    when(phoneCache.findWalletId(existing.phoneNumber())).thenReturn(Maybe.just(existing.id()));
    when(repository.findById(existing.id())).thenReturn(Maybe.just(existing));

    // Act
    var result = service.findByPhoneNumber(existing.phoneNumber());

    // Assert
    result.test().assertValue(existing).assertComplete();
    verify(repository, never()).findByPhoneNumber(anyString());
  }

  @Test
  void resolvesMissedPhoneFromDatabaseAndRepopulatesCache() {
    // Arrange
    Wallet existing = wallet("51987654321", "100.00", "PEN");
    when(phoneCache.findWalletId(existing.phoneNumber())).thenReturn(Maybe.empty());
    when(repository.findByPhoneNumber(existing.phoneNumber())).thenReturn(Maybe.just(existing));
    when(phoneCache.put(existing.phoneNumber(), existing.id())).thenReturn(Completable.complete());

    // Act
    var result = service.findByPhoneNumber(existing.phoneNumber());

    // Assert
    result.test().assertValue(existing).assertComplete();
    verify(phoneCache).put(existing.phoneNumber(), existing.id());
  }

  @Test
  void reportsUnknownPhoneNumberAsNotFound() {
    // Arrange
    when(phoneCache.findWalletId("51999999999")).thenReturn(Maybe.empty());
    when(repository.findByPhoneNumber("51999999999")).thenReturn(Maybe.empty());

    // Act
    var result = service.findByPhoneNumber("51999999999");

    // Assert
    result.test().assertError(ResourceNotFoundException.class);
  }

  @Test
  void transfersBalanceAndPublishesEventOnlyAfterTheTransaction() {
    // Arrange
    Wallet sender = wallet("51911111111", "100.00", "PEN");
    Wallet receiver = wallet("51922222222", "50.00", "PEN");
    Money amount = new Money(new BigDecimal("25.50"), "PEN");
    stubLookup(sender);
    when(phoneCache.findWalletId(receiver.phoneNumber())).thenReturn(Maybe.just(receiver.id()));
    when(repository.findById(receiver.id())).thenReturn(Maybe.just(receiver));
    when(repository.transfer(sender.id(), receiver.id(), amount)).thenReturn(Completable.complete());
    when(publisher.publishTransferRequested(any(TransferRequestedEvent.class)))
        .thenReturn(Completable.complete());

    // Act
    var result =
        service.transfer(
            new TransferCommand(
                sender.id(), receiver.phoneNumber(), amount, "Gift", "corr-transfer"));

    // Assert
    result
        .test()
        .assertValue(
            receipt -> {
              assertEquals(sender.id(), receipt.walletId());
              assertEquals(receiver.phoneNumber(), receipt.destinationPhoneNumber());
              assertEquals(amount, receipt.amount());
              return true;
            })
        .assertComplete();
    InOrder order = inOrder(repository, publisher);
    order.verify(repository).transfer(sender.id(), receiver.id(), amount);
    order.verify(publisher).publishTransferRequested(any(TransferRequestedEvent.class));
  }

  @Test
  void rejectsTransfersThatViolateABusinessRule() {
    // Arrange
    Wallet poor = wallet("51911111111", "10.00", "PEN");
    Wallet receiver = wallet("51922222222", "50.00", "PEN");
    Money amount = new Money(new BigDecimal("25.50"), "PEN");
    stubLookup(poor);
    when(phoneCache.findWalletId(receiver.phoneNumber())).thenReturn(Maybe.just(receiver.id()));
    when(repository.findById(receiver.id())).thenReturn(Maybe.just(receiver));
    when(phoneCache.findWalletId(poor.phoneNumber())).thenReturn(Maybe.just(poor.id()));

    // Act
    var insufficient =
        service.transfer(
            new TransferCommand(poor.id(), receiver.phoneNumber(), amount, null, "corr-1"));
    var self =
        service.transfer(
            new TransferCommand(poor.id(), poor.phoneNumber(), new Money(
                new BigDecimal("1.00"), "PEN"), null, "corr-2"));
    Wallet foreignCurrency = wallet("51933333333", "50.00", "USD");
    when(phoneCache.findWalletId(foreignCurrency.phoneNumber()))
        .thenReturn(Maybe.just(foreignCurrency.id()));
    when(repository.findById(foreignCurrency.id())).thenReturn(Maybe.just(foreignCurrency));
    var mismatched =
        service.transfer(
            new TransferCommand(
                poor.id(), foreignCurrency.phoneNumber(), amount, null, "corr-3"));

    // Assert
    insufficient.test().assertError(BusinessRuleViolationException.class);
    self.test().assertError(BusinessRuleViolationException.class);
    mismatched.test().assertError(BusinessRuleViolationException.class);
    verify(repository, never()).transfer(any(), any(), any());
    verify(publisher, never()).publishTransferRequested(any());
  }

  @Test
  void linksPrimaryCardAndPublishesThePrimaryAccount() {
    // Arrange
    Wallet wallet = wallet("51987654321", "0.00", "PEN");
    DebitCardSnapshot card =
        new DebitCardSnapshot(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), true);
    when(repository.findById(wallet.id())).thenReturn(Maybe.just(wallet));
    when(repository.findCardByCardId(card.cardId())).thenReturn(Maybe.just(card));
    when(repository.save(any(Wallet.class)))
        .thenAnswer(invocation -> Single.just(invocation.getArgument(0)));
    when(publisher.publishWalletAssociated(any(WalletAssociatedEvent.class)))
        .thenReturn(Completable.complete());

    // Act
    var result = service.associate(new AssociateDebitCardCommand(wallet.id(), card.cardId(), "c"));

    // Assert
    result
        .test()
        .assertValue(
            linked -> {
              assertEquals(card.cardId(), linked.cardId());
              assertEquals(card.accountId(), linked.accountId());
              return true;
            })
        .assertComplete();
    var event = ArgumentCaptor.forClass(WalletAssociatedEvent.class);
    verify(publisher).publishWalletAssociated(event.capture());
    assertEquals(card.accountId(), event.getValue().accountId());
  }

  @Test
  void rejectsNonPrimaryAndUnknownDebitCards() {
    // Arrange
    Wallet wallet = wallet("51987654321", "0.00", "PEN");
    DebitCardSnapshot nonPrimary =
        new DebitCardSnapshot(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), false);
    UUID missing = UUID.randomUUID();
    when(repository.findById(wallet.id())).thenReturn(Maybe.just(wallet));
    when(repository.findCardByCardId(nonPrimary.cardId())).thenReturn(Maybe.just(nonPrimary));
    when(repository.findCardByCardId(missing)).thenReturn(Maybe.empty());

    // Act
    var rejected = service.associate(new AssociateDebitCardCommand(wallet.id(), nonPrimary.cardId(), "c"));
    var missingCard = service.associate(new AssociateDebitCardCommand(wallet.id(), missing, "c"));

    // Assert
    rejected.test().assertError(BusinessRuleViolationException.class);
    missingCard.test().assertError(ResourceNotFoundException.class);
    verify(repository, never()).save(any());
    verify(publisher, never()).publishWalletAssociated(any());
  }

  private void stubLookup(Wallet wallet) {
    when(repository.findById(wallet.id())).thenReturn(Maybe.just(wallet));
  }

  private CreateWalletCommand createCommand() {
    return new CreateWalletCommand(
        DocumentType.DNI,
        "12345678",
        "51987654321",
        "490154203237518",
        "user@example.com",
        "corr-1");
  }

  private Wallet wallet(String phoneNumber, String amount, String currency) {
    return new Wallet(
        UUID.randomUUID(),
        DocumentType.DNI,
        "12345678",
        phoneNumber,
        "490154203237518",
        "user@example.com",
        new Money(new BigDecimal(amount), currency),
        null,
        null,
        Instant.parse("2026-01-01T00:00:00Z"),
        0L);
  }
}
