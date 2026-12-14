package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class IdempotencyKeysService {

  private final Map<UUID, Entry> keys = new ConcurrentHashMap<>();
  private final Duration ttl;
  private final Clock clock;

  public IdempotencyKeysService(PaymentProperties properties, Clock clock) {
    this.ttl = properties.getIdempotencyTtl();
    this.clock = clock;
  }

  public UUID keyFor(UUID paymentId) {
    Instant now = clock.instant();
    return keys.compute(paymentId, (id, entry) -> entry == null || !now.isBefore(entry.expiresAt())
        ? new Entry(UUID.randomUUID(), now.plus(ttl))
        : entry).key();
  }

  private record Entry(UUID key, Instant expiresAt) {
  }
}
