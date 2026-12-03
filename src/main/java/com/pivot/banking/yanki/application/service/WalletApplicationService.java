package com.pivot.banking.yanki.application.service;

import com.pivot.banking.yanki.application.port.in.YankiUseCases.AssociateDebitCard;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.AssociateDebitCardCommand;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.CreateWallet;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.CreateWalletCommand;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.GetWalletByPhone;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.TransferByPhone;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.TransferCommand;
import com.pivot.banking.yanki.application.port.out.WalletPhoneCachePort;
import com.pivot.banking.yanki.application.port.out.WalletRepositoryPort;
import com.pivot.banking.yanki.application.port.out.YankiEventPublisher;
import com.pivot.banking.yanki.domain.DebitCardSnapshot;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.TransferReceipt;
import com.pivot.banking.yanki.domain.TransferRequestedEvent;
import com.pivot.banking.yanki.domain.Wallet;
import com.pivot.banking.yanki.domain.WalletAssociatedEvent;
import com.pivot.banking.yanki.domain.WalletCreatedEvent;
import com.pivot.banking.yanki.domain.exception.BusinessRuleViolationException;
import com.pivot.banking.yanki.domain.exception.ResourceNotFoundException;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Coordinates wallet registration, phone lookup, transfers and card association. */
@Service
public class WalletApplicationService
    implements CreateWallet, GetWalletByPhone, TransferByPhone, AssociateDebitCard {

  private final WalletRepositoryPort repository;
  private final WalletPhoneCachePort phoneCache;
  private final YankiEventPublisher publisher;
  private final String defaultCurrency;

  /** Creates the service with its persistence, cache, publisher and configured currency. */
  public WalletApplicationService(
      WalletRepositoryPort repository,
      WalletPhoneCachePort phoneCache,
      YankiEventPublisher publisher,
      @Value("${yanki.default-currency:PEN}") String defaultCurrency) {
    this.repository = repository;
    this.phoneCache = phoneCache;
    this.publisher = publisher;
    this.defaultCurrency = defaultCurrency;
  }

  /** Registers a wallet from document and device data and publishes its created event. */
  @Override
  public Single<Wallet> create(CreateWalletCommand command) {
    if (command == null
        || command.documentType() == null
        || command.documentNumber() == null
        || command.documentNumber().isBlank()
        || command.phoneNumber() == null
        || command.phoneNumber().isBlank()
        || command.imei() == null
        || command.imei().isBlank()
        || command.email() == null
        || !command.email().contains("@")) {
      return Single.error(
          new BusinessRuleViolationException(
              "Document type, document number, phone number, IMEI and email are required"));
    }
    Money initialBalance = new Money(BigDecimal.ZERO.setScale(2), defaultCurrency);
    Wallet wallet =
        Wallet.create(
            UUID.randomUUID(),
            command.documentType(),
            command.documentNumber(),
            command.phoneNumber(),
            command.imei(),
            command.email(),
            initialBalance,
            Instant.now());
    return repository
        .save(wallet)
        .flatMap(
            saved ->
                phoneCache
                    .put(saved.phoneNumber(), saved.id())
                    .andThen(publisher.publishWalletCreated(createdEvent(saved)))
                    .andThen(Single.just(saved)));
  }

  /** Finds a wallet by phone, using the catalog cache before querying the database. */
  @Override
  public Single<Wallet> findByPhoneNumber(String phoneNumber) {
    if (phoneNumber == null || phoneNumber.isBlank()) {
      return Single.error(new IllegalArgumentException("Cell phone number is required"));
    }
    Maybe<Wallet> cached =
        Maybe.defer(
            () -> phoneCache.findWalletId(phoneNumber).flatMap(id -> repository.findById(id)));
    Maybe<Wallet> persisted =
        Maybe.defer(
            () ->
                repository
                    .findByPhoneNumber(phoneNumber)
                    .flatMap(
                        wallet ->
                            phoneCache.put(phoneNumber, wallet.id()).andThen(Maybe.just(wallet))));
    return cached
        .switchIfEmpty(persisted)
        .switchIfEmpty(
            Maybe.error(
                new ResourceNotFoundException(
                    "Wallet not found for phone number: " + phoneNumber)))
        .toSingle();
  }

  /** Debits the sender and credits the destination wallet, then publishes the event. */
  @Override
  public Single<TransferReceipt> transfer(TransferCommand command) {
    if (command == null
        || command.walletId() == null
        || command.destinationPhoneNumber() == null
        || command.destinationPhoneNumber().isBlank()
        || command.amount() == null
        || command.amount().amount().signum() <= 0) {
      return Single.error(
          new BusinessRuleViolationException(
              "Sender wallet, destination phone number and a positive amount are required"));
    }
    return findWallet(command.walletId())
        .flatMap(
            sender ->
                findByPhoneNumber(command.destinationPhoneNumber())
                    .flatMap(receiver -> transferBetween(sender, receiver, command)));
  }

  /** Links a wallet to the primary account of a locally consumed debit card. */
  @Override
  public Single<Wallet> associate(AssociateDebitCardCommand command) {
    if (command == null || command.walletId() == null || command.cardId() == null) {
      return Single.error(
          new BusinessRuleViolationException("Wallet and debit card identifiers are required"));
    }
    return findWallet(command.walletId())
        .flatMap(
            wallet ->
                repository
                    .findCardByCardId(command.cardId())
                    .switchIfEmpty(
                        Maybe.error(
                            new ResourceNotFoundException(
                                "Debit card snapshot not found: " + command.cardId())))
                    .toSingle()
                    .flatMap(card -> link(wallet, card)));
  }

  private Single<Wallet> findWallet(UUID walletId) {
    return repository
        .findById(walletId)
        .switchIfEmpty(Maybe.error(new ResourceNotFoundException("Wallet not found: " + walletId)))
        .toSingle();
  }

  private Single<TransferReceipt> transferBetween(
      Wallet sender, Wallet receiver, TransferCommand command) {
    if (sender.id().equals(receiver.id())) {
      return Single.error(
          new BusinessRuleViolationException("A wallet cannot transfer balance to itself"));
    }
    Money amount = command.amount();
    if (!sender.balance().covers(amount)) {
      return Single.error(new BusinessRuleViolationException("Insufficient wallet balance"));
    }
    if (!receiver.balance().currency().equals(amount.currency())) {
      return Single.error(
          new BusinessRuleViolationException(
              "Sender, receiver and transfer currencies must match"));
    }
    TransferRequestedEvent event =
        new TransferRequestedEvent(
            sender.id(),
            receiver.id(),
            receiver.phoneNumber(),
            amount.amount(),
            amount.currency(),
            command.description(),
            command.correlationId());
    TransferReceipt receipt =
        new TransferReceipt(
            sender.id(),
            receiver.phoneNumber(),
            amount,
            command.description(),
            command.correlationId(),
            Instant.now());
    return repository
        .transfer(sender.id(), receiver.id(), amount)
        .andThen(publisher.publishTransferRequested(event))
        .andThen(Single.just(receipt));
  }

  private Single<Wallet> link(Wallet wallet, DebitCardSnapshot card) {
    if (!card.primaryAccount()) {
      return Single.error(
          new BusinessRuleViolationException(
              "Debit card is not linked to a primary bank account"));
    }
    Wallet associated = wallet.withCard(card.cardId(), card.accountId());
    return repository
        .save(associated)
        .flatMap(
            saved ->
                publisher
                    .publishWalletAssociated(
                        new WalletAssociatedEvent(saved.id(), saved.cardId(), saved.accountId()))
                    .andThen(Single.just(saved)));
  }

  private WalletCreatedEvent createdEvent(Wallet wallet) {
    return new WalletCreatedEvent(
        wallet.id(),
        wallet.documentType(),
        wallet.documentNumber(),
        wallet.phoneNumber(),
        wallet.imei(),
        wallet.email(),
        wallet.balance().amount(),
        wallet.balance().currency(),
        wallet.createdAt());
  }
}
