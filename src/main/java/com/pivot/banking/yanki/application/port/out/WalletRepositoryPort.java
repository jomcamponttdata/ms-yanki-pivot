package com.pivot.banking.yanki.application.port.out;

import com.pivot.banking.yanki.domain.DebitCardSnapshot;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.Wallet;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Single;
import java.util.UUID;

/** Persistence contract for wallets and the locally consumed debit-card read model. */
public interface WalletRepositoryPort {

  /** Persists a wallet with optimistic locking. */
  Single<Wallet> save(Wallet wallet);

  /** Finds a wallet by identifier. */
  Maybe<Wallet> findById(UUID walletId);

  /** Finds a wallet by its registered cell phone number. */
  Maybe<Wallet> findByPhoneNumber(String phoneNumber);

  /** Debits the sender and credits the receiver in one atomic transaction. */
  Completable transfer(UUID senderId, UUID receiverId, Money amount);

  /** Persists a debit-card snapshot consumed from Kafka. */
  Completable saveCard(DebitCardSnapshot snapshot);

  /** Finds a consumed debit-card snapshot by card identifier. */
  Maybe<DebitCardSnapshot> findCardByCardId(UUID cardId);
}
