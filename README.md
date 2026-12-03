# ms-yanki

Yanki mobile wallet. Registration needs only an identity document (DNI, CEX or PASSPORT), a
document number, a cell phone number, an IMEI and an email: **no bank customer record and no
ms-customer REST call are involved**. Payments are addressed only by the destination cell phone
number. Card association uses Kafka events exclusively; this service never calls another
microservice over REST.

## REST contract

Source of truth: `src/main/resources/openapi/ms-yanki.openapi.yml`
(copy: `docs/contratos/ms-yanki.openapi.yml`). DTOs and the API interface are generated from
it at `generate-sources`.

| Method | Path | Description |
| --- | --- | --- |
| POST | `/api/v1/yanki/wallets` | Register a wallet (document, phone, IMEI, email) |
| GET | `/api/v1/yanki/wallets/by-phone/{phoneNumber}` | Find a wallet by phone number |
| POST | `/api/v1/yanki/wallets/{walletId}/transfers` | Send balance to a phone number |
| POST | `/api/v1/yanki/wallets/{walletId}/debit-card` | Link the wallet to a card's primary account |

There is deliberately **no `X-Customer-Id` requirement**. Yanki users may not be bank customers;
the wallet identifier in the path plus the destination phone number identify every operation. If
the gateway strips `X-Customer-Id`, nothing here depends on it.

### Gateway and authentication

The gateway route is `ms-yanki -> lb://YANKI-SERVICE` for `/api/v1/yanki/**`. Its existing
security rule still requires `CUSTOMER` or `ADMIN` on `/api/**`. Consequently, a person without an
ms-customer record still needs a **Keycloak account with a suitable role (for example `CUSTOMER`)**;
that role is only an API-gateway authorization concern and does not create or require a bank
customer record.

## Kafka contract

### Input: `banking.debit-card.created.v1` (binding `debitCardIn-in-0`)

Expected JSON fields:

```json
{
  "cardId": "uuid",
  "customerId": "uuid",
  "accountId": "uuid",
  "primary": true
}
```

Every event is stored in the local `debit_card_snapshots` read model. A missing `primary` flag is
read as `false`; only a primary card can be associated with a wallet. No REST call to
ms-debit-card is made.

### Output: `banking.yanki.wallet.created.v1` (binding `walletCreatedOut-out-0`)

Published after the wallet row is persisted: wallet identifiers, document data, phone number,
IMEI, email, initial balance and currency.

### Output: `banking.yanki.transfer-requested.v1` (binding `transferRequestedOut-out-0`)

```json
{
  "walletId": "uuid",
  "destinationWalletId": "uuid",
  "destinationPhoneNumber": "51912345678",
  "amount": 25.50,
  "currency": "PEN",
  "description": "Wallet transfer",
  "correlationId": "correlation-id"
}
```

The sender debit and receiver credit happen in one local R2DBC transaction guarded by a
`balance_amount >= :amount` predicate. The event is published only after that transaction
commits; downstream services record the movement.

### Output: `banking.yanki.wallet-associated.v1` (binding `walletAssociatedOut-out-0`)

```json
{
  "walletId": "uuid",
  "cardId": "uuid",
  "accountId": "uuid"
}
```

`accountId` is the PRIMARY account of the consumed debit card, so wallet loads can be credited
only there.

## Phone catalog cache

`yanki:wallet-phone:{phoneNumber}` is written to Redis with `ReactiveStringRedisTemplate`. Reads
fall back to an in-memory map when Redis is unavailable or the cached value is malformed; a cache
miss is resolved from `yanki_db` and then repopulates the cache.

## Configuration

All runtime values come from placeholders in `application.yml` / the Config Server file
`config-server/src/main/resources/config/yanki-service.yml`: `YANKI_SERVICE_PORT` (8088),
`YANKI_R2DBC_URL` (`yanki_db`), `YANKI_DEFAULT_CURRENCY` (`PEN`), `KAFKA_BOOTSTRAP_SERVERS`,
`REDIS_HOST`, `REDIS_PORT`, `WALLET_PHONE_TTL` (default `7d`), `YANKI_DEBIT_CARD_GROUP`,
`EUREKA_SERVER_URL`. No secrets are committed.

The phone-to-wallet catalog is cache-aside over `yanki_db`: Redis entries (`yanki:wallet-phone:*`)
expire after `WALLET_PHONE_TTL`, and an expiry is a normal cache miss that reloads from PostgreSQL.
The Kafka consumer group is configurable so the card snapshot read model can be replayed from
`earliest` when needed.

## Verification (module only)

```bash
./mvnw -f ms-yanki/pom.xml checkstyle:check
./mvnw -f ms-yanki/pom.xml test
```
