package com.pivot.banking.yanki.infrastructure.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pivot.banking.yanki.application.port.in.YankiUseCases.AssociateDebitCard;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.AssociateDebitCardCommand;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.CreateWallet;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.CreateWalletCommand;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.GetWalletByPhone;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.TransferByPhone;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.TransferCommand;
import com.pivot.banking.yanki.domain.DocumentType;
import com.pivot.banking.yanki.domain.Money;
import com.pivot.banking.yanki.domain.TransferReceipt;
import com.pivot.banking.yanki.domain.Wallet;
import com.pivot.banking.yanki.domain.exception.BusinessRuleViolationException;
import com.pivot.banking.yanki.domain.exception.ResourceNotFoundException;
import io.reactivex.rxjava3.core.Single;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@ExtendWith(MockitoExtension.class)
class YankiControllerTest {

  private static final String URI = "/api/v1/yanki/wallets";

  @Mock private CreateWallet createWallet;
  @Mock private GetWalletByPhone getWalletByPhone;
  @Mock private TransferByPhone transferByPhone;
  @Mock private AssociateDebitCard associateDebitCard;
  @Spy private YankiRestMapper mapper = new YankiRestMapper();

  private WebTestClient webTestClient;

  @BeforeEach
  void setUp() {
    var controller =
        new YankiController(createWallet, getWalletByPhone, transferByPhone, associateDebitCard, mapper);
    webTestClient =
        WebTestClient.bindToController(controller)
            .controllerAdvice(new YankiExceptionHandler())
            .build();
  }

  @Test
  void registersWalletWithoutCustomerHeader() {
    // Arrange
    Wallet created = wallet("51987654321");
    when(createWallet.create(any(CreateWalletCommand.class))).thenReturn(Single.just(created));

    // Act
    var response =
        webTestClient
            .post()
            .uri(URI)
            .header("X-Correlation-ID", "create-1")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                "{\"documentType\":\"DNI\",\"documentNumber\":\"12345678\","
                    + "\"phoneNumber\":\"51987654321\",\"imei\":\"490154203237518\","
                    + "\"email\":\"user@example.com\"}")
            .exchange();

    // Assert
    response
        .expectStatus()
        .isCreated()
        .expectHeader()
        .valueEquals("Location", URI + "/" + created.id())
        .expectBody()
        .jsonPath("$.phoneNumber")
        .isEqualTo("51987654321");
    var command = ArgumentCaptor.forClass(CreateWalletCommand.class);
    verify(createWallet).create(command.capture());
    assertEquals(DocumentType.DNI, command.getValue().documentType());
    assertEquals("create-1", command.getValue().correlationId());
  }

  @Test
  void findsWalletByPhoneNumber() {
    // Arrange
    Wallet existing = wallet("51987654321");
    when(getWalletByPhone.findByPhoneNumber(existing.phoneNumber()))
        .thenReturn(Single.just(existing));

    // Act
    var response =
        webTestClient.get().uri(URI + "/by-phone/{phone}", existing.phoneNumber()).exchange();

    // Assert
    response.expectStatus().isOk().expectBody().jsonPath("$.id").isEqualTo(existing.id().toString());
  }

  @Test
  void transfersUsingOnlyDestinationPhoneNumber() {
    // Arrange
    UUID walletId = UUID.randomUUID();
    var receipt =
        new TransferReceipt(
            walletId,
            "51912345678",
            new Money(new BigDecimal("25.50"), "PEN"),
            "Gift",
            "transfer-1",
            Instant.parse("2026-01-01T00:00:00Z"));
    when(transferByPhone.transfer(any(TransferCommand.class))).thenReturn(Single.just(receipt));

    // Act
    var response =
        webTestClient
            .post()
            .uri(URI + "/{id}/transfers", walletId)
            .header("X-Correlation-ID", "transfer-1")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                "{\"destinationPhoneNumber\":\"51912345678\",\"amount\":25.50,"
                    + "\"currency\":\"PEN\",\"description\":\"Gift\"}")
            .exchange();

    // Assert
    response
        .expectStatus()
        .isCreated()
        .expectBody()
        .jsonPath("$.destinationPhoneNumber")
        .isEqualTo("51912345678")
        .jsonPath("$.amount")
        .isEqualTo(25.50);
    var command = ArgumentCaptor.forClass(TransferCommand.class);
    verify(transferByPhone).transfer(command.capture());
    assertEquals(walletId, command.getValue().walletId());
    assertEquals("transfer-1", command.getValue().correlationId());
  }

  @Test
  void associatesWalletWithConsumedDebitCard() {
    // Arrange
    UUID walletId = UUID.randomUUID();
    UUID cardId = UUID.randomUUID();
    UUID accountId = UUID.randomUUID();
    Wallet associated =
        new Wallet(
            walletId,
            DocumentType.DNI,
            "12345678",
            "51987654321",
            "490154203237518",
            "user@example.com",
            new Money(new BigDecimal("0.00"), "PEN"),
            cardId,
            accountId,
            Instant.parse("2026-01-01T00:00:00Z"),
            1L);
    when(associateDebitCard.associate(any(AssociateDebitCardCommand.class)))
        .thenReturn(Single.just(associated));

    // Act
    var response =
        webTestClient
            .post()
            .uri(URI + "/{id}/debit-card", walletId)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("{\"cardId\":\"" + cardId + "\"}")
            .exchange();

    // Assert
    response
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.cardId")
        .isEqualTo(cardId.toString())
        .jsonPath("$.accountId")
        .isEqualTo(accountId.toString());
    var command = ArgumentCaptor.forClass(AssociateDebitCardCommand.class);
    verify(associateDebitCard).associate(command.capture());
    assertEquals(cardId, command.getValue().cardId());
  }

  @Test
  void mapsDomainFailuresToProblemResponses() {
    // Arrange
    when(getWalletByPhone.findByPhoneNumber("51999999999"))
        .thenReturn(Single.error(new ResourceNotFoundException("Wallet not found")));
    when(createWallet.create(any(CreateWalletCommand.class)))
        .thenReturn(Single.error(new BusinessRuleViolationException("Invalid document")));

    // Act
    var notFound =
        webTestClient.get().uri(URI + "/by-phone/51999999999").exchange();
    var rejected =
        webTestClient
            .post()
            .uri(URI)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(
                "{\"documentType\":\"DNI\",\"documentNumber\":\"12345678\","
                    + "\"phoneNumber\":\"51987654321\",\"imei\":\"490154203237518\","
                    + "\"email\":\"user@example.com\"}")
            .exchange();

    // Assert
    notFound.expectStatus().isNotFound().expectBody().jsonPath("$.status").isEqualTo(404);
    rejected
        .expectStatus()
        .value(status -> assertEquals(422, status))
        .expectBody()
        .jsonPath("$.detail")
        .isEqualTo("Invalid document");
  }

  private Wallet wallet(String phoneNumber) {
    return new Wallet(
        UUID.randomUUID(),
        DocumentType.DNI,
        "12345678",
        phoneNumber,
        "490154203237518",
        "user@example.com",
        new Money(new BigDecimal("100.00"), "PEN"),
        null,
        null,
        Instant.parse("2026-01-01T00:00:00Z"),
        0L);
  }
}
