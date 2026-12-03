package com.pivot.banking.yanki.infrastructure.adapter.out.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pivot.banking.yanki.domain.DebitCardSnapshot;
import com.pivot.banking.yanki.domain.DocumentType;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.Wallet;
import com.pivot.banking.yanki.domain.exception.BusinessRuleViolationException;
import com.pivot.banking.yanki.domain.exception.ConcurrentModificationException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class R2dbcWalletRepositoryAdapterTest {

  @Mock private SpringDataWalletRepository repository;
  @Mock private SpringDataDebitCardSnapshotRepository cardRepository;
  @Mock private R2dbcEntityTemplate template;
  @Mock private TransactionalOperator transactionalOperator;

  @Mock(answer = Answers.RETURNS_DEEP_STUBS)
  private DatabaseClient databaseClient;

  @InjectMocks private R2dbcWalletRepositoryAdapter adapter;

  @Test
  void savesWalletAndMapsOptimisticFailure() {
    // Arrange
    Wallet wallet = wallet();
    when(repository.save(any(WalletEntity.class)))
        .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)))
        .thenReturn(Mono.error(new OptimisticLockingFailureException("stale")));

    // Act
    var saved = adapter.save(wallet);
    var conflict = adapter.save(wallet);

    // Assert
    saved.test().assertResult(wallet);
    conflict.test().assertError(ConcurrentModificationException.class);
  }

  @Test
  void findsWalletByIdAndByPhoneNumber() {
    // Arrange
    Wallet wallet = wallet();
    when(repository.findById(wallet.id())).thenReturn(Mono.just(WalletEntity.fromDomain(wallet)));
    when(repository.findByPhoneNumber(wallet.phoneNumber()))
        .thenReturn(Mono.just(WalletEntity.fromDomain(wallet)));
    UUID missing = UUID.randomUUID();
    when(repository.findById(missing)).thenReturn(Mono.empty());

    // Act
    var byId = adapter.findById(wallet.id());
    var byPhone = adapter.findByPhoneNumber(wallet.phoneNumber());
    var empty = adapter.findById(missing);

    // Assert
    byId.test().assertValue(wallet).assertComplete();
    byPhone.test().assertValue(wallet).assertComplete();
    empty.test().assertNoValues().assertComplete();
  }

  @Test
  void transfersBothWalletsInsideOneTransaction() {
    // Arrange
    when(template.getDatabaseClient()).thenReturn(databaseClient);
    when(databaseClient
            .sql(anyString())
            .bind(anyString(), any())
            .bind(anyString(), any())
            .fetch()
            .rowsUpdated())
        .thenReturn(Mono.just(1L), Mono.just(1L));
    clearInvocations(databaseClient);
    when(transactionalOperator.transactional(any(Mono.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    Money amount = new Money(new BigDecimal("25.50"), "PEN");
    UUID sender = UUID.randomUUID();
    UUID receiver = UUID.randomUUID();

    // Act
    var result = adapter.transfer(sender, receiver, amount);

    // Assert
    result.test().assertComplete();
    verify(transactionalOperator).transactional(any(Mono.class));
    verify(databaseClient, times(2)).sql(anyString());
  }

  @Test
  void abortsTransferWhenSenderHasInsufficientBalance() {
    // Arrange
    when(template.getDatabaseClient()).thenReturn(databaseClient);
    when(databaseClient
            .sql(anyString())
            .bind(anyString(), any())
            .bind(anyString(), any())
            .fetch()
            .rowsUpdated())
        .thenReturn(Mono.just(0L));
    clearInvocations(databaseClient);
    when(transactionalOperator.transactional(any(Mono.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    // Act
    var result =
        adapter.transfer(
            UUID.randomUUID(),
            UUID.randomUUID(),
            new Money(new BigDecimal("25.50"), "PEN"));

    // Assert
    result.test().assertError(BusinessRuleViolationException.class);
    verify(databaseClient, times(1)).sql(anyString());
  }

  @Test
  void savesAndFindsConsumedDebitCardSnapshot() {
    // Arrange
    UUID cardId = UUID.randomUUID();
    UUID accountId = UUID.randomUUID();
    DebitCardSnapshot snapshot =
        new DebitCardSnapshot(cardId, UUID.randomUUID(), accountId, true);
    when(template.insert(any(DebitCardSnapshotEntity.class)))
        .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
    when(cardRepository.findById(cardId))
        .thenReturn(Mono.just(DebitCardSnapshotEntity.fromDomain(snapshot)));

    // Act
    var saved = adapter.saveCard(snapshot);
    var found = adapter.findCardByCardId(cardId);

    // Assert
    saved.test().assertComplete();
    found.test().assertValue(snapshot).assertComplete();
    assertEquals(accountId, snapshot.accountId());
  }

  private Wallet wallet() {
    return new Wallet(
        UUID.randomUUID(),
        DocumentType.DNI,
        "12345678",
        "51987654321",
        "490154203237518",
        "user@example.com",
        new Money(new BigDecimal("100.00"), "PEN"),
        null,
        null,
        Instant.parse("2026-01-01T00:00:00Z"),
        0L);
  }
}
