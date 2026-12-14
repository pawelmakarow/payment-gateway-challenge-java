package com.checkout.payment.gateway.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.client.BankPaymentRequest;
import com.checkout.payment.gateway.client.BankPaymentResponse;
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class EndpointLoggingAspectTest {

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
  @DisplayName("Should log the exception and keep the response when an endpoint call throws")
  void shouldLogExceptionAndKeepResponseWhenEndpointCallThrows(CapturedOutput output)
      throws Exception {
    mvc.perform(MockMvcRequestBuilders.get("/payment/" + UUID.randomUUID()))
        .andExpect(status().isNotFound());

    assertThat(output.getOut())
        .contains("ERROR")
        .contains("PaymentGatewayController.getPostPaymentEventById(..) failed")
        .contains("EventProcessingException");
  }

  private void authorize() throws Exception {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenReturn(new BankPaymentResponse(true, "code"));
    String request = """
        {
          "cardNumber": "%s",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": 100, "currency": "GBP" },
          "cvv": "123"
        }
        """.formatted(CARD_NUMBER);

    mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header("Idempotency-Key", "log-key-" + UUID.randomUUID())
            .contentType(MediaType.APPLICATION_JSON)
            .content(request))
        .andExpect(status().isCreated());
  }
}
