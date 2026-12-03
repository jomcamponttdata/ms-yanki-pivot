package com.pivot.banking.yanki.infrastructure.adapter.out.persistence;

import com.pivot.banking.yanki.domain.DocumentType;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.Wallet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Table;

/** Relational representation of a Yanki wallet. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table("wallets")
public class WalletEntity {

  @Id private UUID id;
  private String documentType;
  private String documentNumber;
  private String phoneNumber;
  private String imei;
  private String email;
  private BigDecimal balanceAmount;
  private String currency;
  private UUID cardId;
  private UUID accountId;
  @Version private Long version;
  private Instant createdAt;

  /** Converts a domain wallet to its relational row. */
  public static WalletEntity fromDomain(Wallet wallet) {
    return new WalletEntity(
        wallet.id(),
        wallet.documentType().name(),
        wallet.documentNumber(),
        wallet.phoneNumber(),
        wallet.imei(),
        wallet.email(),
        wallet.balance().amount(),
        wallet.balance().currency(),
        wallet.cardId(),
        wallet.accountId(),
        wallet.version(),
        wallet.createdAt());
  }

  /** Rebuilds the domain wallet from its relational row. */
  public Wallet toDomain() {
    return new Wallet(
        id,
        DocumentType.valueOf(documentType),
        documentNumber,
        phoneNumber,
        imei,
        email,
        new Money(balanceAmount, currency),
        cardId,
        accountId,
        createdAt,
        version == null ? 0L : version);
  }
}
