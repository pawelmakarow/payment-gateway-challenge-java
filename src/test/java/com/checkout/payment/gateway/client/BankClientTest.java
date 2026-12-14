package com.checkout.payment.gateway.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class BankClientTest {

  private final RestTemplate restTemplate = new RestTemplate();
  private final MockRestServiceServer bank = MockRestServiceServer.bindTo(restTemplate).build();
  private final BankClient bankClient = new BankClient(restTemplate, "http://bank");

  @Test
  @DisplayName("Should send the bank its own request format when a payment is authorized")
  void shouldSendBankItsOwnRequestFormatWhenPaymentIsAuthorized() {
    bank.expect(requestTo("http://bank/payments"))
        .andExpect(method(HttpMethod.POST))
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

    BankPaymentResponse response = bankClient.authorize(BankPaymentRequest.from(request()));

    bank.verify();
    assertThat(response.isAuthorized()).isTrue();
    assertThat(response.getAuthorizationCode()).isEqualTo("0bb07405-6d44-4b50-a14f-7ae0beff13ad");
  }

  @Test
  @DisplayName("Should report the bank unavailable when it answers 503")
  void shouldReportBankUnavailableWhenItAnswers503() {
    bank.expect(requestTo("http://bank/payments"))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    assertThatThrownBy(() -> bankClient.authorize(BankPaymentRequest.from(request())))
        .isInstanceOf(BankUnavailableException.class);
  }

  @Test
  @DisplayName("Should report a bank timeout when the bank does not answer in time")
  void shouldReportBankTimeoutWhenBankDoesNotAnswerInTime() {
    bank.expect(requestTo("http://bank/payments"))
        .andRespond(withException(new SocketTimeoutException("Read timed out")));

    assertThatThrownBy(() -> bankClient.authorize(BankPaymentRequest.from(request())))
        .isInstanceOf(BankTimeoutException.class);
  }

  private static PostPaymentRequest request() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(new CardNumber("2222405343248877"));
    request.setExpiry(new CardExpiry(4, 2027));
    request.setAmount(new Amount(100, new Currency("GBP")));
    request.setCvv(new CardCvv("123"));
    return request;
  }
}
