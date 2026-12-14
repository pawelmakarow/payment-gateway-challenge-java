package com.checkout.payment.gateway.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.client.BankPaymentRequest;
import com.checkout.payment.gateway.client.BankUnavailableException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class BankClientLoggingAspectTest {

  private static final String CARD_NUMBER = "2222405343248877";

  @Autowired
  private BankClient bankClient;
  @Autowired
  private RestTemplate restTemplate;

  private MockRestServiceServer bank;

  @BeforeEach
  void bindBank() {
    bank = MockRestServiceServer.bindTo(restTemplate).build();
  }

  @Test
  @DisplayName("Should log the request and the response when a bank call succeeds")
  void shouldLogRequestAndResponseWhenBankCallSucceeds(CapturedOutput output) {
    authorizeWithBank();

    assertThat(output.getOut())
        .contains("INFO")
        .contains("BankClient.authorize(..) request: [BankPaymentRequest{")
        .contains("BankClient.authorize(..) response: BankPaymentResponse{authorized=true");
  }

  @Test
  @DisplayName("Should mask the card number and the CVV when the bank request is logged")
  void shouldMaskCardNumberAndCvvWhenBankRequestIsLogged(CapturedOutput output) {
    authorizeWithBank();

    assertThat(output.getOut())
        .contains("cardNumber=****8877")
        .contains("cvv=***")
        .doesNotContain(CARD_NUMBER);
  }

  @Test
  @DisplayName("Should log the exception and rethrow it when a bank call fails")
  void shouldLogExceptionAndRethrowItWhenBankCallFails(CapturedOutput output) {
    bank.expect(method(HttpMethod.POST))
        .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

    assertThatThrownBy(() -> bankClient.authorize(BankPaymentRequest.from(request()),
        UUID.randomUUID()))
        .isInstanceOf(BankUnavailableException.class);
    assertThat(output.getOut())
        .contains("ERROR")
        .contains("BankClient.authorize(..) failed")
        .contains("BankUnavailableException");
  }

  private void authorizeWithBank() {
    bank.expect(method(HttpMethod.POST))
        .andRespond(withSuccess("""
            { "authorized": true, "authorization_code": "code" }
            """, MediaType.APPLICATION_JSON));

    bankClient.authorize(BankPaymentRequest.from(request()), UUID.randomUUID());
    bank.verify();
  }

  private static PostPaymentRequest request() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(new CardNumber(CARD_NUMBER));
    request.setExpiry(new CardExpiry(4, 2099));
    request.setAmount(new Amount(100, new Currency("GBP")));
    request.setCvv(new CardCvv("123"));
    return request;
  }
}
