package com.checkout.payment.gateway.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Tag("integration")
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class BankSimulatorIT {

  @Autowired
  private TestRestTemplate rest;

  @Test
  @DisplayName("Should authorize and save the payment when the card ends in an odd digit")
  void shouldAuthorizeAndSavePaymentWhenCardEndsInOddDigit() {
    ResponseEntity<String> response = authorize("2222405343248877", newKey());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(status(response)).isEqualTo(PaymentStatus.AUTHORIZED.getName());
    ResponseEntity<String> saved =
        rest.getForEntity("/payment/" + JsonPath.read(response.getBody(), "$.id"), String.class);
    assertThat(saved.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(status(saved)).isEqualTo(PaymentStatus.AUTHORIZED.getName());
  }

  @Test
  @DisplayName("Should decline the payment when the card ends in an even digit")
  void shouldDeclinePaymentWhenCardEndsInEvenDigit() {
    ResponseEntity<String> response = authorize("2222405343248112", newKey());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(status(response)).isEqualTo(PaymentStatus.DECLINED.getName());
  }

  @Test
  @DisplayName("Should answer 503 Error when the card ends in 0")
  void shouldAnswer503ErrorWhenCardEndsInZero() {
    ResponseEntity<String> response = authorize("2222405343248870", newKey());

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    assertThat(status(response)).isEqualTo(PaymentStatus.ERROR.getName());
    assertThat(JsonPath.<String>read(response.getBody(), "$.errorCode"))
        .isEqualTo("bankUnavailable");
  }

  @Test
  @DisplayName("Should answer the same payment when the key and body repeat")
  void shouldAnswerSamePaymentWhenKeyAndBodyRepeat() {
    String key = newKey();

    ResponseEntity<String> first = authorize("2222405343248877", key);
    ResponseEntity<String> second = authorize("2222405343248877", key);

    assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(JsonPath.<String>read(second.getBody(), "$.id"))
        .isEqualTo(JsonPath.<String>read(first.getBody(), "$.id"));
  }

  private ResponseEntity<String> authorize(String cardNumber, String idempotencyKey) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("Idempotency-Key", idempotencyKey);
    String body = """
        {
          "cardNumber": "%s",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": 100, "currency": "GBP" },
          "cvv": "123"
        }
        """.formatted(cardNumber);
    return rest.postForEntity("/authorize", new HttpEntity<>(body, headers), String.class);
  }

  private static String status(ResponseEntity<String> response) {
    return JsonPath.read(response.getBody(), "$.status");
  }

  private static String newKey() {
    return UUID.randomUUID().toString();
  }
}
