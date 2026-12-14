package com.checkout.payment.gateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.client.BankPaymentRequest;
import com.checkout.payment.gateway.client.BankPaymentResponse;
import com.checkout.payment.gateway.client.BankTimeoutException;
import com.checkout.payment.gateway.client.BankUnavailableException;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PaymentGatewayServiceTest {

  private static final String CARD_NUMBER = "2222405343248877";
  private static final String CVV = "123";

  private final BankClient bankClient = mock(BankClient.class);
  private final PaymentsRepository repository = spy(new PaymentsRepository());
  private final PaymentGatewayService service = new PaymentGatewayService(repository, bankClient);

  @Test
  @DisplayName("Should save an authorized payment when the bank authorizes it")
  void shouldSaveAuthorizedPaymentWhenBankAuthorizesIt() {
    bankAnswers(true);

    PostPaymentResponse payment = service.processPayment(request());

    assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
    assertThat(repository.get(payment.getId())).contains(payment);
    verify(bankClient).authorize(any(BankPaymentRequest.class), eq(payment.getId()));
  }

  @Test
  @DisplayName("Should save a declined payment when the bank declines it")
  void shouldSaveDeclinedPaymentWhenBankDeclinesIt() {
    bankAnswers(false);

    PostPaymentResponse payment = service.processPayment(request());

    assertThat(payment.getStatus()).isEqualTo(PaymentStatus.DECLINED);
    assertThat(repository.get(payment.getId())).contains(payment);
  }

  @Test
  @DisplayName("Should keep only the last four digits when the payment is saved")
  void shouldKeepOnlyLastFourDigitsWhenPaymentIsSaved() throws Exception {
    bankAnswers(true);

    PostPaymentResponse payment = service.processPayment(request());

    assertThat(payment.getCardNumberLastFour()).isEqualTo("8877");
    assertThat(payment.getExpiryMonth()).isEqualTo(4);
    assertThat(payment.getExpiryYear()).isEqualTo(2027);
    assertThat(payment.getAmount()).isEqualTo(new Amount(100, new Currency("GBP")));
    String saved = new ObjectMapper().writeValueAsString(payment) + payment;
    assertThat(saved).doesNotContain(CARD_NUMBER).doesNotContain("\"" + CVV + "\"");
  }

  @Test
  @DisplayName("Should save an unknown payment when the bank does not answer in time")
  void shouldSaveUnknownPaymentWhenBankDoesNotAnswerInTime() {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new BankTimeoutException("timeout", null));

    PostPaymentResponse payment = service.processPayment(request());

    assertThat(payment.getStatus()).isEqualTo(PaymentStatus.UNKNOWN);
    assertThat(repository.get(payment.getId())).contains(payment);
  }

  @Test
  @DisplayName("Should save nothing when the bank is unavailable")
  void shouldSaveNothingWhenBankIsUnavailable() {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new BankUnavailableException("unavailable", null));

    assertThatThrownBy(() -> service.processPayment(request()))
        .isInstanceOf(BankUnavailableException.class);
    verify(repository, never()).add(any());
  }

  private void bankAnswers(boolean authorized) {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenReturn(new BankPaymentResponse(authorized, authorized ? "code" : ""));
  }

  private static PostPaymentRequest request() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(new CardNumber(CARD_NUMBER));
    request.setExpiry(new CardExpiry(4, 2027));
    request.setAmount(new Amount(100, new Currency("GBP")));
    request.setCvv(new CardCvv(CVV));
    return request;
  }
}
