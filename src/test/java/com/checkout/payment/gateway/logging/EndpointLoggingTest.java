package com.checkout.payment.gateway.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.client.BankPaymentRequest;
import com.checkout.payment.gateway.client.BankPaymentResponse;
import com.checkout.payment.gateway.client.BankUnavailableException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class EndpointLoggingTest {

  private static final String CARD_NUMBER = "2222405343248877";

  @Autowired
  private MockMvc mvc;
  @MockBean
  private BankClient bankClient;

  @Test
  @DisplayName("Should log the request and the response when an endpoint call succeeds")
  void shouldLogRequestAndResponseWhenEndpointCallSucceeds(CapturedOutput output)
      throws Exception {
    authorize();

    assertThat(output.getOut())
        .contains("INFO")
        .contains("PaymentGatewayController.authorize(..) request: [log-key-")
        .contains("PaymentGatewayController.authorize(..) response: <201 CREATED");
  }

  @Test
  @DisplayName("Should mask the card number and the CVV when the request is logged")
  void shouldMaskCardNumberAndCvvWhenRequestIsLogged(CapturedOutput output) throws Exception {
    authorize();

    assertThat(output.getOut())
        .contains("cardNumber=****8877")
        .contains("cvv=***")
        .doesNotContain(CARD_NUMBER);
  }

  @Test
  @DisplayName("Should warn once with the id and no stack trace when the payment is not found")
  void shouldWarnOnceWithIdAndNoStackTraceWhenPaymentIsNotFound(CapturedOutput output)
      throws Exception {
    UUID id = UUID.randomUUID();

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + id))
        .andExpect(status().isNotFound());

    assertThat(output.getOut())
        .contains("WARN")
        .contains("PaymentGatewayController.getPostPaymentEventById(..) failed: Payment " + id
            + " not found")
        .containsOnlyOnce("Payment " + id + " not found")
        .doesNotContain("ERROR")
        .doesNotContain("PaymentNotFoundException");
  }

  @Test
  @DisplayName("Should warn once with no stack trace when the bank is unavailable")
  void shouldWarnOnceWithNoStackTraceWhenBankIsUnavailable(CapturedOutput output)
      throws Exception {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new BankUnavailableException("The bank could not be reached", null));

    mvc.perform(authorizeRequest())
        .andExpect(status().isServiceUnavailable());

    assertThat(output.getOut())
        .contains("WARN")
        .contains("PaymentGatewayController.authorize(..) failed: The bank could not be reached")
        .containsOnlyOnce("The bank could not be reached")
        .doesNotContain("ERROR")
        .doesNotContain("BankUnavailableException");
  }

  @Test
  @DisplayName("Should log the stack trace when an endpoint call throws an unexpected exception")
  void shouldLogStackTraceWhenEndpointCallThrowsUnexpectedException(CapturedOutput output) {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new IllegalStateException("unexpected"));

    assertThatThrownBy(() -> mvc.perform(authorizeRequest()))
        .hasRootCauseInstanceOf(IllegalStateException.class);

    assertThat(output.getOut())
        .contains("ERROR")
        .contains("PaymentGatewayController.authorize(..) failed")
        .contains("java.lang.IllegalStateException: unexpected")
        .contains("\tat ");
  }

  @Test
  @DisplayName("Should not log the OpenAPI document when it is requested")
  void shouldNotLogOpenApiDocumentWhenItIsRequested(CapturedOutput output) throws Exception {
    mvc.perform(MockMvcRequestBuilders.get("/v3/api-docs"))
        .andExpect(status().isOk());

    assertThat(output.getOut()).doesNotContain("openapiJson");
  }

  private void authorize() throws Exception {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenReturn(new BankPaymentResponse(true, "code"));

    mvc.perform(authorizeRequest())
        .andExpect(status().isCreated());
  }

  private static MockHttpServletRequestBuilder authorizeRequest() {
    String request = """
        {
          "cardNumber": "%s",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": 100, "currency": "GBP" },
          "cvv": "123"
        }
        """.formatted(CARD_NUMBER);

    return MockMvcRequestBuilders.post("/authorize")
        .header("Idempotency-Key", "log-key-" + UUID.randomUUID())
        .contentType(MediaType.APPLICATION_JSON)
        .content(request);
  }
}
