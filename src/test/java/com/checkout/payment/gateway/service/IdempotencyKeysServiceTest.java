package com.checkout.payment.gateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IdempotencyKeysServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final UUID PAYMENT_ID = UUID.randomUUID();

  private final Clock clock = mock(Clock.class);
  private final IdempotencyKeysService keys = new IdempotencyKeysService(properties(), clock);

  @Test
  @DisplayName("Should give each payment its own key when keys are asked for two payments")
  void shouldGiveEachPaymentItsOwnKeyWhenKeysAreAskedForTwoPayments() {
    when(clock.instant()).thenReturn(NOW);

    assertThat(keys.keyFor(PAYMENT_ID)).isNotEqualTo(keys.keyFor(UUID.randomUUID()));
  }

  @Test
  @DisplayName("Should give the same key when the payment asks again within 24 hours")
  void shouldGiveSameKeyWhenPaymentAsksAgainWithin24Hours() {
    when(clock.instant()).thenReturn(NOW, NOW.plus(Duration.ofHours(24).minusMinutes(1)));

    assertThat(keys.keyFor(PAYMENT_ID)).isEqualTo(keys.keyFor(PAYMENT_ID));
  }

  @Test
  @DisplayName("Should give a new key when the payment asks again after 24 hours")
  void shouldGiveNewKeyWhenPaymentAsksAgainAfter24Hours() {
    when(clock.instant()).thenReturn(NOW, NOW.plus(Duration.ofHours(24)));

    assertThat(keys.keyFor(PAYMENT_ID)).isNotEqualTo(keys.keyFor(PAYMENT_ID));
  }

  private static PaymentProperties properties() {
    PaymentProperties properties = new PaymentProperties();
    properties.setIdempotencyTtl(Duration.ofHours(24));
    return properties;
  }
}
