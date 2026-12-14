package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.exception.InvalidIdempotencyKeyException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class IdempotencyKeysService {

  private final Map<UUID, Entry> keys = new ConcurrentHashMap<>();
  private final Map<String, ClientEntry> clientKeys = new ConcurrentHashMap<>();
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

  public UUID paymentIdFor(String clientKey, PostPaymentRequest request) {
    Instant now = clock.instant();
    int hash = hash(request);
    ClientEntry entry = clientKeys.compute(clientKey, (key, existing) ->
        existing == null || !now.isBefore(existing.expiresAt())
            ? new ClientEntry(hash, UUID.randomUUID(), now.plus(ttl))
            : existing);
    if (entry.hash() != hash) {
      throw new InvalidIdempotencyKeyException(
          "Idempotency key was already used with a different request");
    }
    return entry.paymentId();
  }

  private static int hash(PostPaymentRequest request) {
    return Objects.hash(
        request.getCardNumber().getValue(),
        request.getExpiry().getMonth(),
        request.getExpiry().getYear(),
        request.getAmount().getValue(),
        request.getAmount().getCurrency().getCode(),
        request.getCvv().getValue());
  }

  private record Entry(UUID key, Instant expiresAt) {
  }

  private record ClientEntry(int hash, UUID paymentId, Instant expiresAt) {
  }
}
