package com.pivot.banking.yanki.infrastructure.adapter.in;

import com.pivot.banking.yanki.adapter.in.dto.DebitCardAssociationRequest;
import com.pivot.banking.yanki.adapter.in.dto.TransferRequest;
import com.pivot.banking.yanki.adapter.in.dto.WalletCreateRequest;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.AssociateDebitCardCommand;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.CreateWalletCommand;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.TransferCommand;
import com.pivot.banking.yanki.domain.DocumentType;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.Wallet;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Converts generated REST DTOs to commands and domain objects to responses. */
@Component
public class YankiRestMapper {

  /** Converts a wallet registration request and its HTTP correlation identifier. */
  public CreateWalletCommand toCreateCommand(WalletCreateRequest request, String correlationId) {
    return new CreateWalletCommand(
        DocumentType.valueOf(request.getDocumentType().getValue()),
        request.getDocumentNumber(),
        request.getPhoneNumber(),
        request.getImei(),
        request.getEmail(),
        correlationId);
  }

  /** Converts a transfer request for the wallet identified in the path. */
  public TransferCommand toTransferCommand(
      UUID walletId, TransferRequest request, String correlationId) {
    return new TransferCommand(
        walletId,
        request.getDestinationPhoneNumber(),
        new Money(request.getAmount(), request.getCurrency()),
        request.getDescription(),
        correlationId);
  }

  /** Converts a debit-card association request for the wallet identified in the path. */
  public AssociateDebitCardCommand toAssociationCommand(
      UUID walletId, DebitCardAssociationRequest request, String correlationId) {
    return new AssociateDebitCardCommand(walletId, request.getCardId(), correlationId);
  }

  /** Converts a domain wallet to its REST representation. */
  public com.pivot.banking.yanki.adapter.in.dto.WalletResponse toWalletResponse(Wallet wallet) {
    var response =
        new com.pivot.banking.yanki.adapter.in.dto.WalletResponse(
            wallet.id(),
            com.pivot.banking.yanki.adapter.in.dto.DocumentType.valueOf(
                wallet.documentType().name()),
            wallet.documentNumber(),
            wallet.phoneNumber(),
            wallet.imei(),
            wallet.email(),
            wallet.balance().amount(),
            wallet.balance().currency(),
            OffsetDateTime.ofInstant(wallet.createdAt(), ZoneOffset.UTC));
    response.setCardId(wallet.cardId());
    response.setAccountId(wallet.accountId());
    return response;
  }

  /** Converts a domain transfer receipt to its REST representation. */
  public com.pivot.banking.yanki.adapter.in.dto.TransferReceipt toTransferResponse(
      com.pivot.banking.yanki.domain.TransferReceipt receipt) {
    var response =
        new com.pivot.banking.yanki.adapter.in.dto.TransferReceipt(
            receipt.walletId(),
            receipt.destinationPhoneNumber(),
            receipt.amount().amount(),
            receipt.amount().currency(),
            receipt.correlationId(),
            OffsetDateTime.ofInstant(receipt.createdAt(), ZoneOffset.UTC));
    response.setDescription(receipt.description());
    return response;
  }
}
