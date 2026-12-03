package com.pivot.banking.yanki.infrastructure.adapter.out.persistence;

import com.pivot.banking.yanki.application.port.out.WalletRepositoryPort;
import com.pivot.banking.yanki.domain.DebitCardSnapshot;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.Wallet;
import com.pivot.banking.yanki.domain.exception.BusinessRuleViolationException;
import com.pivot.banking.yanki.domain.exception.ConcurrentModificationException;
import com.pivot.banking.yanki.domain.exception.ResourceNotFoundException;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.util.UUID;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

/** R2DBC implementation of the wallet persistence port. */
@Repository
public class R2dbcWalletRepositoryAdapter implements WalletRepositoryPort {

  private static final String DEBIT_SQL =
      "UPDATE wallets SET balance_amount = balance_amount - :amount, version = version + 1 "
          + "WHERE id = :id AND balance_amount >= :amount";
  private static final String CREDIT_SQL =
      "UPDATE wallets SET balance_amount = balance_amount + :amount, version = version + 1 "
          + "WHERE id = :id";

  private final SpringDataWalletRepository repository;
  private final SpringDataDebitCardSnapshotRepository cardRepository;
  private final R2dbcEntityTemplate template;
  private final TransactionalOperator transactionalOperator;

  /** Creates the adapter with the repositories, query template and reactive operator. */
  public R2dbcWalletRepositoryAdapter(
      SpringDataWalletRepository repository,
      SpringDataDebitCardSnapshotRepository cardRepository,
      R2dbcEntityTemplate template,
      TransactionalOperator transactionalOperator) {
    this.repository = repository;
    this.cardRepository = cardRepository;
    this.template = template;
    this.transactionalOperator = transactionalOperator;
  }

  /** Saves a wallet with optimistic locking. */
  @Override
  @Transactional
  public Single<Wallet> save(Wallet wallet) {
    Mono<Wallet> result =
        repository
            .save(WalletEntity.fromDomain(wallet))
            .map(WalletEntity::toDomain)
            .onErrorMap(
                OptimisticLockingFailureException.class,
                failure -> new ConcurrentModificationException(wallet.id()));
    return RxJava3Adapter.monoToSingle(result);
  }

  /** Finds a wallet by identifier. */
  @Override
  public Maybe<Wallet> findById(UUID walletId) {
    Mono<Wallet> result = repository.findById(walletId).map(WalletEntity::toDomain);
    return RxJava3Adapter.monoToMaybe(result);
  }

  /** Finds a wallet by its registered cell phone number. */
  @Override
  public Maybe<Wallet> findByPhoneNumber(String phoneNumber) {
    Mono<Wallet> result = repository.findByPhoneNumber(phoneNumber).map(WalletEntity::toDomain);
    return RxJava3Adapter.monoToMaybe(result);
  }

  /** Debits the sender and credits the receiver in one atomic database transaction. */
  @Override
  public Completable transfer(UUID senderId, UUID receiverId, Money amount) {
    Mono<Long> debit =
        template
            .getDatabaseClient()
            .sql(DEBIT_SQL)
            .bind("amount", amount.amount())
            .bind("id", senderId)
            .fetch()
            .rowsUpdated();
    Mono<Long> updated =
        transactionalOperator.transactional(
            debit.flatMap(
                rows -> {
                  if (rows != 1L) {
                    return Mono.error(
                        new BusinessRuleViolationException("Insufficient wallet balance"));
                  }
                  return template
                      .getDatabaseClient()
                      .sql(CREDIT_SQL)
                      .bind("amount", amount.amount())
                      .bind("id", receiverId)
                      .fetch()
                      .rowsUpdated()
                      .flatMap(
                          credited -> {
                            if (credited != 1L) {
                              return Mono.error(
                                  new ResourceNotFoundException(
                                      "Destination wallet not found: " + receiverId));
                            }
                            return Mono.just(credited);
                          });
                }));
    return RxJava3Adapter.monoToCompletable(updated.then());
  }

  /** Persists a debit-card snapshot consumed from Kafka. */
  @Override
  @Transactional
  public Completable saveCard(DebitCardSnapshot snapshot) {
    Mono<Void> result = template.insert(DebitCardSnapshotEntity.fromDomain(snapshot)).then();
    return RxJava3Adapter.monoToCompletable(result);
  }

  /** Finds a locally consumed debit-card snapshot by card identifier. */
  @Override
  public Maybe<DebitCardSnapshot> findCardByCardId(UUID cardId) {
    Mono<DebitCardSnapshot> result =
        cardRepository.findById(cardId).map(DebitCardSnapshotEntity::toDomain);
    return RxJava3Adapter.monoToMaybe(result);
  }
}
