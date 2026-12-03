package com.pivot.banking.yanki.infrastructure.adapter.in;

import com.pivot.banking.yanki.adapter.in.api.YankiApi;
import com.pivot.banking.yanki.adapter.in.dto.DebitCardAssociationRequest;
import com.pivot.banking.yanki.adapter.in.dto.TransferRequest;
import com.pivot.banking.yanki.adapter.in.dto.WalletCreateRequest;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.AssociateDebitCard;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.CreateWallet;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.GetWalletByPhone;
import com.pivot.banking.yanki.application.port.in.YankiUseCases.TransferByPhone;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ServerWebExchange;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

/** REST adapter for Yanki wallet endpoints. */
@Controller
public class YankiController implements YankiApi {

  private static final String PATH = "/api/v1/yanki/wallets";

  private final CreateWallet createWallet;
  private final GetWalletByPhone getWalletByPhone;
  private final TransferByPhone transferByPhone;
  private final AssociateDebitCard associateDebitCard;
  private final YankiRestMapper mapper;

  /** Creates the controller with its use cases and REST mapper. */
  public YankiController(
      CreateWallet createWallet,
      GetWalletByPhone getWalletByPhone,
      TransferByPhone transferByPhone,
      AssociateDebitCard associateDebitCard,
      YankiRestMapper mapper) {
    this.createWallet = createWallet;
    this.getWalletByPhone = getWalletByPhone;
    this.transferByPhone = transferByPhone;
    this.associateDebitCard = associateDebitCard;
    this.mapper = mapper;
  }

  /** Registers a wallet from the document, phone, IMEI and email in the request body. */
  @Override
  public Mono<ResponseEntity<com.pivot.banking.yanki.adapter.in.dto.WalletResponse>> createWallet(
      Mono<WalletCreateRequest> request, ServerWebExchange exchange) {
    return request
        .flatMap(
            body ->
                RxJava3Adapter.singleToMono(
                    createWallet.create(mapper.toCreateCommand(body, correlationId(exchange)))))
        .map(mapper::toWalletResponse)
        .map(
            wallet ->
                ResponseEntity.created(URI.create(PATH + "/" + wallet.getId())).body(wallet));
  }

  /** Finds the wallet registered with a cell phone number. */
  @Override
  public Mono<ResponseEntity<com.pivot.banking.yanki.adapter.in.dto.WalletResponse>>
      getWalletByPhoneNumber(String phoneNumber, ServerWebExchange exchange) {
    return RxJava3Adapter.singleToMono(getWalletByPhone.findByPhoneNumber(phoneNumber))
        .map(mapper::toWalletResponse)
        .map(ResponseEntity::ok);
  }

  /** Transfers wallet balance to the wallet registered with the destination phone number. */
  @Override
  public Mono<ResponseEntity<com.pivot.banking.yanki.adapter.in.dto.TransferReceipt>>
      transferByPhone(
          UUID walletId, Mono<TransferRequest> request, ServerWebExchange exchange) {
    return request
        .flatMap(
            body ->
                RxJava3Adapter.singleToMono(
                    transferByPhone.transfer(
                        mapper.toTransferCommand(
                            walletId, body, correlationId(exchange)))))
        .map(mapper::toTransferResponse)
        .map(
            receipt ->
                ResponseEntity.created(
                        URI.create(PATH + "/" + walletId + "/transfers"))
                    .body(receipt));
  }

  /** Links the wallet to the primary account of a consumed bank debit card. */
  @Override
  public Mono<ResponseEntity<com.pivot.banking.yanki.adapter.in.dto.WalletResponse>>
      associateDebitCard(
          UUID walletId,
          Mono<DebitCardAssociationRequest> request,
          ServerWebExchange exchange) {
    return request
        .flatMap(
            body ->
                RxJava3Adapter.singleToMono(
                    associateDebitCard.associate(
                        mapper.toAssociationCommand(
                            walletId, body, correlationId(exchange)))))
        .map(mapper::toWalletResponse)
        .map(ResponseEntity::ok);
  }

  private String correlationId(ServerWebExchange exchange) {
    String responseHeader = exchange.getResponse().getHeaders().getFirst("X-Correlation-ID");
    return responseHeader != null
        ? responseHeader
        : exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");
  }
}
