package com.pivot.banking.yanki.application.port.out;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import java.util.UUID;

/** Cache contract for the phone-number-to-wallet catalog. */
public interface WalletPhoneCachePort {

  /** Stores the wallet associated with a cell phone number. */
  Completable put(String phoneNumber, UUID walletId);

  /** Looks up a wallet identifier by cell phone number. */
  Maybe<UUID> findWalletId(String phoneNumber);
}
