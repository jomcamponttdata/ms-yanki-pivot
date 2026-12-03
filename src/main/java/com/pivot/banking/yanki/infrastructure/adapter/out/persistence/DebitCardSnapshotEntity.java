package com.pivot.banking.yanki.infrastructure.adapter.out.persistence;

import com.pivot.banking.yanki.domain.DebitCardSnapshot;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/** Relational representation of a locally consumed bank debit card. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table("debit_card_snapshots")
public class DebitCardSnapshotEntity {

  @Id private UUID cardId;
  private UUID customerId;
  private UUID accountId;
  private boolean primaryAccount;

  /** Converts a domain snapshot to its relational row. */
  public static DebitCardSnapshotEntity fromDomain(DebitCardSnapshot snapshot) {
    return new DebitCardSnapshotEntity(
        snapshot.cardId(),
        snapshot.customerId(),
        snapshot.accountId(),
        snapshot.primaryAccount());
  }

  /** Rebuilds the domain snapshot from its relational row. */
  public DebitCardSnapshot toDomain() {
    return new DebitCardSnapshot(cardId, customerId, accountId, primaryAccount);
  }
}
