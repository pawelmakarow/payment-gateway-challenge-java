package com.checkout.payment.gateway.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.metrics.BankCallOutcome;
import com.checkout.payment.gateway.metrics.PaymentMetrics;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import com.checkout.payment.gateway.service.IdempotencyKeysService;
import java.net.SocketTimeoutException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class BankClientTest {

  private static final UUID PAYMENT_ID = UUID.fromString("7d0f5a0e-3c3b-4b8e-9a39-2f1f3f0c6a11");

  private final RestTemplate restTemplate = new RestTemplate();
  private final MockRestServiceServer bank = MockRestServiceServer.bindTo(restTemplate).build();
  private final IdempotencyKeysService keys = new IdempotencyKeysService(properties(),
      Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
  private final PaymentMetrics metrics = mock(PaymentMetrics.class);
  private final BankClient bankClient =
      new BankClient(restTemplate, keys, metrics, "http://bank");

  @Test
  @DisplayName("Should send the bank its own request format and key when a payment is authorized")
  void shouldSendBankItsOwnRequestFormatAndKeyWhenPaymentIsAuthorized() {
    bank.expect(requestTo("http://bank/payments"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header(BankClient.IDEMPOTENCY_KEY, keys.keyFor(PAYMENT_ID).toString()))
        .andExpect(content().json("""
            {
              "card_number": "2222405343248877",
              "expiry_date": "04/2027",
              "currency": "GBP",
              "amount": 100,
              "cvv": "123"
            }
            """, true))
        .andRespond(withSuccess("""
            { "authorized": true, "authorization_code": "0bb07405-6d44-4b50-a14f-7ae0beff13ad" }
            """, MediaType.APPLICATION_JSON));

    BankPaymentResponse response =
        bankClient.authorize(BankPaymentRequest.from(request()), PAYMENT_ID);

    bank.verify();
    assertThat(response.isAuthorized()).isTrue();
    assertThat(response.getAuthorizationCode()).isEqualTo("0bb07405-6d44-4b50-a14f-7ae0beff13ad");
    verify(metrics).recordBankCall(BankCallOutcome.AUTHORIZED);
  }

  @Test
  @DisplayName("Should count a declined bank call when the bank declines the payment")
  void shouldCountDeclinedBankCallWhenBankDeclinesPayment() {
    bank.expect(requestTo("http://bank/payments"))
        .andRespond(withSuccess("""
            { "authorized": false, "authorization_code": "" }
            """, MediaType.APPLICATION_JSON));

    BankPaymentResponse response =
        bankClient.authorize(BankPaymentRequest.from(request()), PAYMENT_ID);

    assertThat(response.isAuthorized()).isFalse();
    verify(metrics).recordBankCall(BankCallOutcome.DECLINED);
  }

  @Test
  @DisplayName("Should report the bank unavailable when it answers 503")
  void shouldReportBankUnavailableWhenItAnswers503() {
    bank.expect(requestTo("http://bank/payments"))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    assertThatThrownBy(() -> bankClient.authorize(BankPaymentRequest.from(request()), PAYMENT_ID))
        .isInstanceOf(BankUnavailableException.class);
    verify(metrics).recordBankCall(BankCallOutcome.UNAVAILABLE);
  }

  @Test
  @DisplayName("Should report a bank timeout when the bank does not answer in time")
  void shouldReportBankTimeoutWhenBankDoesNotAnswerInTime() {
    bank.expect(requestTo("http://bank/payments"))
        .andRespond(withException(new SocketTimeoutException("Read timed out")));

    assertThatThrownBy(() -> bankClient.authorize(BankPaymentRequest.from(request()), PAYMENT_ID))
        .isInstanceOf(BankTimeoutException.class);
    verify(metrics).recordBankCall(BankCallOutcome.TIMEOUT);
  }

  private static PaymentProperties properties() {
    PaymentProperties properties = new PaymentProperties();
    properties.setIdempotencyTtl(Duration.ofHours(24));
    return properties;
  }

  private static PostPaymentRequest request() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(new CardNumber("2222405343248877"));
    request.setExpiry(new CardExpiry(4, 2027));
    request.setAmount(new Amount(100L, new Currency("GBP")));
    request.setCvv(new CardCvv("123"));
    return request;
  }
}
