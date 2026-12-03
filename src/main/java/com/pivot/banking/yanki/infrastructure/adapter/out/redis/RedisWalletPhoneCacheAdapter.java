package com.pivot.banking.yanki.infrastructure.adapter.out.redis;

import com.pivot.banking.yanki.application.port.out.WalletPhoneCachePort;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Maybe;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Repository;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

/** Redis-backed phone-to-wallet catalog with an in-memory fallback. */
@Repository
public class RedisWalletPhoneCacheAdapter implements WalletPhoneCachePort {

  private static final Logger LOGGER = LoggerFactory.getLogger(RedisWalletPhoneCacheAdapter.class);
  private static final String KEY_PREFIX = "yanki:wallet-phone:";

  private final ReactiveStringRedisTemplate redisTemplate;
  private final Duration ttl;
  private final Map<String, UUID> localWallets = new ConcurrentHashMap<>();

  /** Creates the adapter with the reactive Redis template, the TTL and an empty local catalog. */
  public RedisWalletPhoneCacheAdapter(
      ReactiveStringRedisTemplate redisTemplate,
      @Value("${banking.cache.wallet-phone-ttl:7d}") Duration ttl) {
    this.redisTemplate = redisTemplate;
    this.ttl = ttl;
  }

  /** Caches a phone number in memory and, when reachable, in Redis. */
  @Override
  public Completable put(String phoneNumber, UUID walletId) {
    localWallets.put(phoneNumber, walletId);
    Mono<Boolean> write =
        redisTemplate
            .opsForValue()
            .set(key(phoneNumber), walletId.toString(), ttl)
            .onErrorResume(
                failure -> {
                  LOGGER.warn("Redis unavailable; phone catalog kept in memory only", failure);
                  return Mono.just(false);
                });
    return RxJava3Adapter.monoToCompletable(write.then());
  }

  /** Looks up a wallet identifier in Redis, falling back to the in-memory catalog. */
  @Override
  public Maybe<UUID> findWalletId(String phoneNumber) {
    Mono<UUID> cached =
        redisTemplate
            .opsForValue()
            .get(key(phoneNumber))
            .flatMap(
                value -> {
                  try {
                    return Mono.just(UUID.fromString(value));
                  } catch (IllegalArgumentException failure) {
                    LOGGER.warn("Invalid cached wallet identifier; using local catalog", failure);
                    return Mono.empty();
                  }
                })
            .onErrorResume(
                failure -> {
                  LOGGER.warn("Redis unavailable; using local phone catalog", failure);
                  return Mono.empty();
                })
            .switchIfEmpty(Mono.justOrEmpty(localWallets.get(phoneNumber)));
    return RxJava3Adapter.monoToMaybe(cached);
  }

  private String key(String phoneNumber) {
    return KEY_PREFIX + phoneNumber;
  }
}
