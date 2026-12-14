package com.checkout.payment.gateway.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@Tag("integration")
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class SlowBankIT {

  private static final ServerSocket SLOW_BANK = openSlowBankConnection();

  @Autowired
  private TestRestTemplate rest;

  @DynamicPropertySource
  static void bank(DynamicPropertyRegistry registry) {
    registry.add("bank.url", () -> "http://localhost:" + SLOW_BANK.getLocalPort());
    registry.add("bank.read-timeout", () -> "500ms");
  }

  @AfterAll
  static void closeSlowBankConnection() throws IOException {
    SLOW_BANK.close();
  }

  @Test
  @DisplayName("Should answer 202 Unknown and keep the payment when the bank does not answer")
  void shouldAnswer202UnknownAndKeepPaymentWhenBankDoesNotAnswer() {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("Idempotency-Key", UUID.randomUUID().toString());
    String body = """
        {
          "cardNumber": "2222405343248877",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": 100, "currency": "GBP" },
          "cvv": "123"
        }
        """;

    ResponseEntity<String> response =
        rest.postForEntity("/authorize", new HttpEntity<>(body, headers), String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    assertThat(JsonPath.<String>read(response.getBody(), "$.status"))
        .isEqualTo(PaymentStatus.UNKNOWN.getName());
    ResponseEntity<String> saved =
        rest.getForEntity("/payment/" + JsonPath.read(response.getBody(), "$.id"), String.class);
    assertThat(saved.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(JsonPath.<String>read(saved.getBody(), "$.status"))
        .isEqualTo(PaymentStatus.UNKNOWN.getName());
  }

  private static ServerSocket openSlowBankConnection() {
    try {
      return new ServerSocket(0);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
