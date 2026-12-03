package com.pivot.banking.yanki.application.port.in;

import com.pivot.banking.yanki.domain.DebitCardCreatedEvent;
import com.pivot.banking.yanki.domain.DocumentType;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.TransferReceipt;
import com.pivot.banking.yanki.domain.Wallet;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;
import java.util.UUID;

/** Inbound contracts for Yanki registration, phone lookup, transfers and card association. */
public final class YankiUseCases {

  private YankiUseCases() {}

  /** Data required to register a wallet; no bank customer identifier is involved. */
  public record CreateWalletCommand(
      DocumentType documentType,
      String documentNumber,
      String phoneNumber,
      String imei,
      String email,
      String correlationId) {}

  /** Data required to send wallet balance to a registered cell phone number. */
  public record TransferCommand(
      UUID walletId,
      String destinationPhoneNumber,
      Money amount,
      String description,
      String correlationId) {}

  /** Data required to link a wallet to a consumed bank debit card. */
  public record AssociateDebitCardCommand(
      UUID walletId, UUID cardId, String correlationId) {}

  /** Registers a wallet without requiring a bank customer. */
  public interface CreateWallet {
    Single<Wallet> create(CreateWalletCommand command);
  }

  /** Finds a wallet by the cell phone number used for payments. */
  public interface GetWalletByPhone {
    Single<Wallet> findByPhoneNumber(String phoneNumber);
  }

  /** Transfers balance to the wallet registered for a destination phone number. */
  public interface TransferByPhone {
    Single<TransferReceipt> transfer(TransferCommand command);
  }

  /** Links a wallet to the primary account of a consumed debit card. */
  public interface AssociateDebitCard {
    Single<Wallet> associate(AssociateDebitCardCommand command);
  }

  /** Applies a consumed debit-card-created event to the local read model. */
  public interface ApplyDebitCardSnapshot {
    Completable apply(DebitCardCreatedEvent event);
  }
}
