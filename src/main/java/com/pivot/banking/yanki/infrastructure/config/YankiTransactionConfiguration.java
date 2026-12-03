package com.pivot.banking.yanki.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;

/** Reactive transaction infrastructure used by the atomic wallet transfer. */
@Configuration
public class YankiTransactionConfiguration {

  /** Exposes the reactive operator bound to the R2DBC transaction manager. */
  @Bean
  @ConditionalOnMissingBean
  public TransactionalOperator transactionalOperator(
      ReactiveTransactionManager transactionManager) {
    return TransactionalOperator.create(transactionManager);
  }
}
