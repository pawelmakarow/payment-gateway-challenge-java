package com.checkout.payment.gateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.exception.InvalidIdempotencyKeyException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IdempotencyKeysServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
  private static final UUID PAYMENT_ID = UUID.randomUUID();
  private static final String CLIENT_KEY = "client-key-1";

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

  @Test
  @DisplayName("Should give the same payment id when the client key and body repeat")
  void shouldGiveSamePaymentIdWhenClientKeyAndBodyRepeat() {
    when(clock.instant()).thenReturn(NOW, NOW.plus(Duration.ofHours(24).minusMinutes(1)));

    assertThat(keys.paymentIdFor(CLIENT_KEY, request(100)))
        .isEqualTo(keys.paymentIdFor(CLIENT_KEY, request(100)));
  }

  @Test
  @DisplayName("Should reject the client key when it repeats with a different body")
  void shouldRejectClientKeyWhenItRepeatsWithDifferentBody() {
    when(clock.instant()).thenReturn(NOW);
    keys.paymentIdFor(CLIENT_KEY, request(100));

    assertThatThrownBy(() -> keys.paymentIdFor(CLIENT_KEY, request(200)))
        .isInstanceOf(InvalidIdempotencyKeyException.class);
  }

  @Test
  @DisplayName("Should give a new payment id when the client key repeats after 24 hours")
  void shouldGiveNewPaymentIdWhenClientKeyRepeatsAfter24Hours() {
    when(clock.instant()).thenReturn(NOW, NOW.plus(Duration.ofHours(24)));

    assertThat(keys.paymentIdFor(CLIENT_KEY, request(100)))
        .isNotEqualTo(keys.paymentIdFor(CLIENT_KEY, request(100)));
  }

  private static PostPaymentRequest request(long amount) {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(new CardNumber("2222405343248877"));
    request.setExpiry(new CardExpiry(4, 2099));
    request.setAmount(new Amount(amount, new Currency("GBP")));
    request.setCvv(new CardCvv("123"));
    return request;
  }

  private static PaymentProperties properties() {
    PaymentProperties properties = new PaymentProperties();
    properties.setIdempotencyTtl(Duration.ofHours(24));
    return properties;
  }
}
