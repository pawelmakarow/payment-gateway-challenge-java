package com.checkout.payment.gateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.client.BankPaymentRequest;
import com.checkout.payment.gateway.client.BankPaymentResponse;
import com.checkout.payment.gateway.client.BankTimeoutException;
import com.checkout.payment.gateway.client.BankUnavailableException;
import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.InvalidIdempotencyKeyException;
import com.checkout.payment.gateway.metrics.PaymentMetrics;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PaymentGatewayServiceTest {

  private static final String CARD_NUMBER = "2222405343248877";
  private static final String CVV = "123";
  private static final String CLIENT_KEY = "client-key-1";

  private final BankClient bankClient = mock(BankClient.class);
  private final PaymentsRepository repository = spy(new PaymentsRepository());
  private final IdempotencyKeysService keys = new IdempotencyKeysService(properties(),
      Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
  private final PaymentMetrics metrics = mock(PaymentMetrics.class);
  private final PaymentGatewayService service =
      new PaymentGatewayService(repository, bankClient, keys, metrics);

  @Test
  @DisplayName("Should save an authorized payment when the bank authorizes it")
  void shouldSaveAuthorizedPaymentWhenBankAuthorizesIt() {
    bankAnswers(true);

    PostPaymentResponse payment = service.processPayment(request(), CLIENT_KEY);

    assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    assertThat(repository.get(payment.getId())).contains(payment);
    verify(bankClient).authorize(any(BankPaymentRequest.class), eq(payment.getId()));
    verify(metrics).record(PaymentStatus.AUTHORIZED);
  }

  @Test
  @DisplayName("Should save a declined payment when the bank declines it")
  void shouldSaveDeclinedPaymentWhenBankDeclinesIt() {
    bankAnswers(false);

    PostPaymentResponse payment = service.processPayment(request(), CLIENT_KEY);

    assertThat(payment.getStatus()).isEqualTo(PaymentStatus.DECLINED);
    assertThat(repository.get(payment.getId())).contains(payment);
    verify(metrics).record(PaymentStatus.DECLINED);
  }

  @Test
  @DisplayName("Should keep only the last four digits when the payment is saved")
  void shouldKeepOnlyLastFourDigitsWhenPaymentIsSaved() throws Exception {
    bankAnswers(true);

    PostPaymentResponse payment = service.processPayment(request(), CLIENT_KEY);

    assertThat(payment.getCardNumberLastFour()).isEqualTo("8877");
    assertThat(payment.getExpiryMonth()).isEqualTo(4);
    assertThat(payment.getExpiryYear()).isEqualTo(2027);
    assertThat(payment.getAmount()).isEqualTo(new Amount(100L, new Currency("GBP")));
    String saved = new ObjectMapper().writeValueAsString(payment) + payment;
    assertThat(saved).doesNotContain(CARD_NUMBER).doesNotContain("\"" + CVV + "\"");
  }

  @Test
  @DisplayName("Should save an unknown payment when the bank does not answer in time")
  void shouldSaveUnknownPaymentWhenBankDoesNotAnswerInTime() {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new BankTimeoutException("timeout", null));

    PostPaymentResponse payment = service.processPayment(request(), CLIENT_KEY);

    assertThat(payment.getStatus()).isEqualTo(PaymentStatus.UNKNOWN);
    assertThat(repository.get(payment.getId())).contains(payment);
    verify(metrics).record(PaymentStatus.UNKNOWN);
  }

  @Test
  @DisplayName("Should save nothing when the bank is unavailable")
  void shouldSaveNothingWhenBankIsUnavailable() {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new BankUnavailableException("unavailable", null));

    assertThatThrownBy(() -> service.processPayment(request(), CLIENT_KEY))
        .isInstanceOf(BankUnavailableException.class);
    verify(repository, never()).add(any());
  }

  @Test
  @DisplayName("Should replay without the bank or a new count when the key and body repeat")
  void shouldReplayWithoutBankOrNewCountWhenKeyAndBodyRepeat() {
    bankAnswers(true);

    PostPaymentResponse first = service.processPayment(request(), CLIENT_KEY);
    PostPaymentResponse second = service.processPayment(request(), CLIENT_KEY);

    assertThat(second).isEqualTo(first);
    verify(bankClient, times(1)).authorize(any(BankPaymentRequest.class), any(UUID.class));
    verify(metrics, times(1)).record(PaymentStatus.AUTHORIZED);
  }

  @Test
  @DisplayName("Should reject without the bank when the key repeats with a different body")
  void shouldRejectWithoutBankWhenKeyRepeatsWithDifferentBody() {
    bankAnswers(true);
    service.processPayment(request(), CLIENT_KEY);
    PostPaymentRequest other = request();
    other.setAmount(new Amount(200L, new Currency("GBP")));

    assertThatThrownBy(() -> service.processPayment(other, CLIENT_KEY))
        .isInstanceOf(InvalidIdempotencyKeyException.class);
    verify(bankClient, times(1)).authorize(any(BankPaymentRequest.class), any(UUID.class));
  }

  @Test
  @DisplayName("Should ask the bank again and update the payment when an unknown one is retried")
  void shouldAskBankAgainAndUpdatePaymentWhenUnknownOneIsRetried() {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new BankTimeoutException("timeout", null))
        .thenReturn(new BankPaymentResponse(true, "code"));

    PostPaymentResponse unknown = service.processPayment(request(), CLIENT_KEY);
    PostPaymentResponse retried = service.processPayment(request(), CLIENT_KEY);

    assertThat(unknown.getStatus()).isEqualTo(PaymentStatus.UNKNOWN);
    assertThat(retried.getId()).isEqualTo(unknown.getId());
    assertThat(retried.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    assertThat(repository.get(unknown.getId())).contains(retried);
    verify(bankClient, times(2)).authorize(any(BankPaymentRequest.class), eq(unknown.getId()));
  }

  @ParameterizedTest
  @EnumSource(names = {"AUTHORIZED", "DECLINED"})
  @DisplayName("Should keep the final payment when a simultaneous request times out later")
  void shouldKeepFinalPaymentWhenSimultaneousRequestTimesOutLater(PaymentStatus status) {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenAnswer(call -> {
          service.processPayment(request(), CLIENT_KEY);
          throw new BankTimeoutException("timeout", null);
        })
        .thenReturn(new BankPaymentResponse(status == PaymentStatus.AUTHORIZED, "code"));

    PostPaymentResponse payment = service.processPayment(request(), CLIENT_KEY);

    assertThat(payment.getStatus()).isEqualTo(status);
    assertThat(repository.get(payment.getId())).contains(payment);
    verify(metrics).record(status);
    verify(metrics, never()).record(PaymentStatus.UNKNOWN);
  }

  @Test
  @DisplayName("Should count the payment once when two simultaneous requests are authorized")
  void shouldCountPaymentOnceWhenTwoSimultaneousRequestsAreAuthorized() {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenAnswer(call -> {
          service.processPayment(request(), CLIENT_KEY);
          return new BankPaymentResponse(true, "code");
        })
        .thenReturn(new BankPaymentResponse(true, "code"));

    service.processPayment(request(), CLIENT_KEY);

    verify(bankClient, times(2)).authorize(any(BankPaymentRequest.class), any(UUID.class));
    verify(metrics, times(1)).record(PaymentStatus.AUTHORIZED);
  }

  private void bankAnswers(boolean authorized) {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenReturn(new BankPaymentResponse(authorized, authorized ? "code" : ""));
  }

  private static PostPaymentRequest request() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(new CardNumber(CARD_NUMBER));
    request.setExpiry(new CardExpiry(4, 2027));
    request.setAmount(new Amount(100L, new Currency("GBP")));
    request.setCvv(new CardCvv(CVV));
    return request;
  }

  private static PaymentProperties properties() {
    PaymentProperties properties = new PaymentProperties();
    properties.setIdempotencyTtl(Duration.ofHours(24));
    return properties;
  }
}
