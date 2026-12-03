package com.pivot.banking.yanki.infrastructure.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.pivot.banking.yanki.adapter.in.dto.DebitCardAssociationRequest;
import com.pivot.banking.yanki.adapter.in.dto.DocumentType;
import com.pivot.banking.yanki.adapter.in.dto.TransferRequest;
import com.pivot.banking.yanki.adapter.in.dto.WalletCreateRequest;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.Wallet;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Unit tests for REST DTO conversion. */
class YankiRestMapperTest {

  private final YankiRestMapper mapper = new YankiRestMapper();

  @Test
  void mapsRegistrationRequestToCustomerlessCommand() {
    var request =
        new WalletCreateRequest(
            DocumentType.PASSPORT, "AB123", "51987654321", "490154203237518", "user@example.com");

    var command = mapper.toCreateCommand(request, "corr-1");

    assertEquals(com.pivot.banking.yanki.domain.DocumentType.PASSPORT, command.documentType());
    assertEquals("51987654321", command.phoneNumber());
    assertEquals("corr-1", command.correlationId());
  }

  @Test
  void mapsTransferAndAssociationRequests() {
    UUID walletId = UUID.randomUUID();
    UUID cardId = UUID.randomUUID();
    var transfer =
        mapper.toTransferCommand(
            walletId,
            new TransferRequest("51912345678", new BigDecimal("25.50"), "PEN"),
            "corr-2");
    var association =
        mapper.toAssociationCommand(walletId, new DebitCardAssociationRequest(cardId), "corr-3");

    assertEquals(walletId, transfer.walletId());
    assertEquals("51912345678", transfer.destinationPhoneNumber());
    assertEquals(new Money(new BigDecimal("25.50"), "PEN"), transfer.amount());
    assertEquals(cardId, association.cardId());
  }

  @Test
  void mapsDomainWalletAndReceiptToResponses() {
    Wallet wallet = wallet();
    var response = mapper.toWalletResponse(wallet);

    assertEquals(wallet.id(), response.getId());
    assertEquals(DocumentType.DNI, response.getDocumentType());
    assertEquals("PEN", response.getCurrency());
    assertNull(response.getCardId());
    assertNull(response.getAccountId());

    var receipt =
        mapper.toTransferResponse(
            new com.pivot.banking.yanki.domain.TransferReceipt(
                wallet.id(),
                "51912345678",
                new Money(new BigDecimal("25.50"), "PEN"),
                "Gift",
                "corr-4",
                Instant.parse("2026-01-01T00:00:00Z")));
    assertEquals(new BigDecimal("25.50"), receipt.getAmount());
    assertEquals("Gift", receipt.getDescription());

    Wallet linked = wallet.withCard(UUID.randomUUID(), UUID.randomUUID());
    assertEquals(linked.cardId(), mapper.toWalletResponse(linked).getCardId());
  }

  private Wallet wallet() {
    return new Wallet(
        UUID.randomUUID(),
        com.pivot.banking.yanki.domain.DocumentType.DNI,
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
