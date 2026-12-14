package com.checkout.payment.gateway.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PostPaymentRequestTest {

  private static final String CARD_NUMBER = "1111111111111111";
  private static final String REQUEST = """
      {
        "cardNumber": "1111111111111111",
        "expiryMonth": 4,
        "expiryYear": 2027,
        "currency": "GBP",
        "amount": 100,
        "cvv": "123"
      }
      """;

  private final ObjectMapper objectMapper = new ObjectMapper();

  @Test
  @DisplayName("Should show only the last four digits when the request is printed")
  void shouldShowOnlyLastFourDigitsForToStringCall() throws Exception {
    PostPaymentRequest request = objectMapper.readValue(REQUEST, PostPaymentRequest.class);

    assertThat(request.toString())
        .contains("cardNumber=****1111")
        .doesNotContain(CARD_NUMBER);
  }

  @Test
  @DisplayName("Should show no CVV digit when the request is printed")
  void shouldShowNoCvvDigitWhenRequestIsPrinted() throws Exception {
    PostPaymentRequest request = objectMapper.readValue(REQUEST, PostPaymentRequest.class);

    assertThat(request.toString())
        .contains("cvv=***")
        .doesNotContain("123");
  }
}
