package com.pivot.banking.yanki.infrastructure.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.r2dbc.repository.R2dbcRepository;

/** Spring Data repository for locally consumed debit-card snapshots. */
public interface SpringDataDebitCardSnapshotRepository
    extends R2dbcRepository<DebitCardSnapshotEntity, UUID> {}
