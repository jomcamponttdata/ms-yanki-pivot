package com.pivot.banking.yanki.infrastructure.adapter.out.redis;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class RedisWalletPhoneCacheAdapterTest {

  private static final String PHONE = "51987654321";
  private static final String KEY = "yanki:wallet-phone:" + PHONE;
  private static final Duration TTL = Duration.ofDays(7);
  private static final UUID WALLET_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

  @Mock private ReactiveStringRedisTemplate redisTemplate;
  @Mock private ReactiveValueOperations<String, String> valueOperations;

  private RedisWalletPhoneCacheAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new RedisWalletPhoneCacheAdapter(redisTemplate, TTL);
  }

  @Test
  void cachesAndReadsWalletIdByPhoneNumber() {
    // Arrange
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    when(valueOperations.set(anyString(), anyString(), eq(TTL))).thenReturn(Mono.just(true));
    when(valueOperations.get(KEY)).thenReturn(Mono.just(WALLET_ID.toString()));

    // Act
    var saved = adapter.put(PHONE, WALLET_ID);
    var found = adapter.findWalletId(PHONE);

    // Assert
    saved.test().assertComplete();
    found.test().assertValue(WALLET_ID).assertComplete();
    verify(valueOperations).set(eq(KEY), eq(WALLET_ID.toString()), eq(TTL));
    verify(valueOperations).get(KEY);
  }

  @Test
  void fallsBackToMemoryWhenRedisReadFails() {
    // Arrange
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    when(valueOperations.set(anyString(), anyString(), eq(TTL))).thenReturn(Mono.just(true));
    when(valueOperations.get(KEY)).thenReturn(Mono.error(new RuntimeException("redis down")));

    // Act
    adapter.put(PHONE, WALLET_ID).test().assertComplete();
    var result = adapter.findWalletId(PHONE);

    // Assert
    result.test().assertValue(WALLET_ID).assertComplete();
  }

  @Test
  void fallsBackToMemoryForMalformedCachedValue() {
    // Arrange
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    when(valueOperations.set(anyString(), anyString(), eq(TTL))).thenReturn(Mono.just(true));
    when(valueOperations.get(KEY)).thenReturn(Mono.just("garbage"));

    // Act
    adapter.put(PHONE, WALLET_ID).test().assertComplete();
    var result = adapter.findWalletId(PHONE);

    // Assert
    result.test().assertValue(WALLET_ID).assertComplete();
  }

  @Test
  void keepsCatalogInMemoryWhenRedisWriteFails() {
    // Arrange
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    when(valueOperations.set(anyString(), anyString(), eq(TTL)))
        .thenReturn(Mono.error(new RuntimeException("redis down")));
    when(valueOperations.get(KEY)).thenReturn(Mono.empty());

    // Act
    var saved = adapter.put(PHONE, WALLET_ID);
    var found = adapter.findWalletId(PHONE);

    // Assert
    saved.test().assertComplete();
    found.test().assertValue(WALLET_ID).assertComplete();
  }

  @Test
  void returnsEmptyWhenPhoneNumberIsUnknown() {
    // Arrange
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    when(valueOperations.get(KEY)).thenReturn(Mono.empty());

    // Act
    var result = adapter.findWalletId(PHONE);

    // Assert
    result.test().assertNoValues().assertComplete();
  }
}
