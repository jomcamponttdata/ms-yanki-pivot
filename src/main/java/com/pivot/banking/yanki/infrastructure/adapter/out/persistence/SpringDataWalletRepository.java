package com.pivot.banking.yanki.infrastructure.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Mono;

/** Spring Data repository for wallet rows. */
public interface SpringDataWalletRepository extends R2dbcRepository<WalletEntity, UUID> {

  /** Finds the wallet registered with a cell phone number. */
  Mono<WalletEntity> findByPhoneNumber(String phoneNumber);
}
