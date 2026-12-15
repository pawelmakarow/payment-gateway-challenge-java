package com.checkout.payment.gateway.controller;


import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.client.BankPaymentRequest;
import com.checkout.payment.gateway.client.BankPaymentResponse;
import com.checkout.payment.gateway.client.BankTimeoutException;
import com.checkout.payment.gateway.client.BankUnavailableException;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.metrics.PaymentMetrics;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerTest {

  private static final String IDEMPOTENCY_KEY = "Idempotency-Key";

  @Autowired
  private MockMvc mvc;
  @Autowired
  PaymentsRepository paymentsRepository;
  @MockBean
  private BankClient bankClient;
  @MockBean
  private PaymentMetrics paymentMetrics;

  @Test
  @DisplayName("Should return the saved payment when its id exists")
  void shouldReturnSavedPaymentWhenItsIdExists() throws Exception {
    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(UUID.randomUUID());
    payment.setAmount(new Amount(10L, new Currency("USD")));
    payment.setStatus(PaymentStatus.AUTHORIZED);
    payment.setExpiryMonth(12);
    payment.setExpiryYear(2024);
    payment.setCardNumberLastFour("4321");

    paymentsRepository.add(payment);

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + payment.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(payment.getStatus().getName()))
        .andExpect(jsonPath("$.cardNumberLastFour").value(payment.getCardNumberLastFour()))
        .andExpect(jsonPath("$.expiryMonth").value(payment.getExpiryMonth()))
        .andExpect(jsonPath("$.expiryYear").value(payment.getExpiryYear()))
        .andExpect(jsonPath("$.amount.value").value(10))
        .andExpect(jsonPath("$.amount.currency").value("USD"));
  }

  @Test
  @DisplayName("Should return 404 when the id is unknown")
  void shouldReturn404WhenIdIsUnknown() throws Exception {
    mvc.perform(MockMvcRequestBuilders.get("/payment/" + UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(content().string(""));
  }

  @Test
  @DisplayName("Should answer 422 with one error per field when the request is invalid")
  void shouldAnswer422WithOneErrorPerFieldWhenRequestIsInvalid() throws Exception {
    String request = """
        {
          "cardNumber": "1234",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": 100, "currency": "GBP" },
          "cvv": "98"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, UUID.randomUUID().toString())
            .contentType(MediaType.APPLICATION_JSON).content(request))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
        .andExpect(jsonPath("$.errors.length()").value(2))
        .andExpect(jsonPath("$.errors[?(@.field == 'cardNumber')].errorCode")
            .value("cardNumberInvalid"))
        .andExpect(jsonPath("$.errors[?(@.field == 'cvv')].errorCode").value("cvvInvalid"))
        .andExpect(content().string(not(containsString("1234"))));
    verify(paymentMetrics).record(PaymentStatus.REJECTED);
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "{ \"currency\": \"GBP\" }",
      "{ \"value\": null, \"currency\": \"GBP\" }",
      "{ \"value\": \"\", \"currency\": \"GBP\" }"
  })
  @DisplayName("Should answer 422 Rejected without the bank when the amount value is missing")
  void shouldAnswer422RejectedWithoutBankWhenAmountValueIsMissing(String amount)
      throws Exception {
    String request = """
        {
          "cardNumber": "2222405343248877",
          "expiry": { "month": 4, "year": 2099 },
          "amount": %s,
          "cvv": "123"
        }
        """.formatted(amount);

    mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, UUID.randomUUID().toString())
            .contentType(MediaType.APPLICATION_JSON).content(request))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
        .andExpect(jsonPath("$.errors.length()").value(1))
        .andExpect(jsonPath("$.errors[0].field").value("amount"))
        .andExpect(jsonPath("$.errors[0].errorMessage").value("Amount value is required"));
    verify(bankClient, never()).authorize(any(BankPaymentRequest.class), any(UUID.class));
    verify(paymentMetrics).record(PaymentStatus.REJECTED);
  }

  @ParameterizedTest
  @CsvSource(delimiter = '|', value = {
      "amount | 4   | 10.99",
      "amount | 4   | \"abc\"",
      "amount | 4   | true",
      "expiry | 4.5 | 100"
  })
  @DisplayName("Should answer 422 Rejected without the bank when a field has the wrong type")
  void shouldAnswer422RejectedWithoutBankWhenFieldHasWrongType(String field, String month,
      String amount) throws Exception {
    String request = """
        {
          "cardNumber": "2222405343248877",
          "expiry": { "month": %s, "year": 2099 },
          "amount": { "value": %s, "currency": "GBP" },
          "cvv": "123"
        }
        """.formatted(month, amount);

    mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, UUID.randomUUID().toString())
            .contentType(MediaType.APPLICATION_JSON).content(request))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(content().json("""
            {
              "status": "Rejected",
              "errors": [{
                "field": "%s",
                "errorCode": "%sInvalid",
                "errorMessage": "Value has the wrong type"
              }]
            }
            """.formatted(field, field), true));
    verify(bankClient, never()).authorize(any(BankPaymentRequest.class), any(UUID.class));
    verify(paymentMetrics).record(PaymentStatus.REJECTED);
  }

  @Test
  @DisplayName("Should answer 400 when the request is not valid JSON")
  void shouldAnswer400WhenRequestIsNotValidJson() throws Exception {
    mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, UUID.randomUUID().toString())
            .contentType(MediaType.APPLICATION_JSON).content("{ \"amount\": { \"value\": 100 oops"))
        .andExpect(status().isBadRequest());
    verify(bankClient, never()).authorize(any(BankPaymentRequest.class), any(UUID.class));
  }

  @Test
  @DisplayName("Should save and return the payment when the bank authorizes it")
  void shouldSaveAndReturnPaymentWhenBankAuthorizesIt() throws Exception {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenReturn(new BankPaymentResponse(true, "code"));
    String request = """
        {
          "cardNumber": "2222405343248877",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": 100, "currency": "GBP" },
          "cvv": "123"
        }
        """;

    String body = mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, UUID.randomUUID().toString())
            .contentType(MediaType.APPLICATION_JSON).content(request))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value(PaymentStatus.AUTHORIZED.getName()))
        .andExpect(jsonPath("$.cardNumberLastFour").value("8877"))
        .andReturn().getResponse().getContentAsString();
    String id = JsonPath.read(body, "$.id");

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id))
        .andExpect(jsonPath("$.status").value(PaymentStatus.AUTHORIZED.getName()))
        .andExpect(jsonPath("$.amount.value").value(100))
        .andExpect(jsonPath("$.amount.currency").value("GBP"));
  }

  @Test
  @DisplayName("Should answer 503 Error when the bank is unavailable")
  void shouldAnswer503ErrorWhenBankIsUnavailable() throws Exception {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new BankUnavailableException("unavailable", null));
    String request = """
        {
          "cardNumber": "2222405343248877",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": 100, "currency": "GBP" },
          "cvv": "123"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, UUID.randomUUID().toString())
            .contentType(MediaType.APPLICATION_JSON).content(request))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.status").value(PaymentStatus.ERROR.getName()))
        .andExpect(jsonPath("$.errorCode").value("bankUnavailable"));
    verify(paymentMetrics).record(PaymentStatus.ERROR);
  }

  @Test
  @DisplayName("Should answer 202 Unknown and keep the payment when the bank times out")
  void shouldAnswer202UnknownAndKeepPaymentWhenBankTimesOut() throws Exception {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenThrow(new BankTimeoutException("timeout", null));
    String request = """
        {
          "cardNumber": "2222405343248877",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": 100, "currency": "GBP" },
          "cvv": "123"
        }
        """;

    String body = mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, UUID.randomUUID().toString())
            .contentType(MediaType.APPLICATION_JSON).content(request))
        .andExpect(status().isAccepted())
        .andExpect(jsonPath("$.status").value(PaymentStatus.UNKNOWN.getName()))
        .andReturn().getResponse().getContentAsString();
    String id = JsonPath.read(body, "$.id");

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(PaymentStatus.UNKNOWN.getName()));
  }

  @Test
  @DisplayName("Should answer 422 Rejected without the bank when the idempotency key is missing")
  void shouldAnswer422RejectedWithoutBankWhenIdempotencyKeyIsMissing() throws Exception {
    mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .contentType(MediaType.APPLICATION_JSON).content(validRequest(100)))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
        .andExpect(jsonPath("$.errors[0].field").value("idempotencyKey"))
        .andExpect(jsonPath("$.errors[0].errorCode").value("idempotencyKeyInvalid"));
    verify(bankClient, never()).authorize(any(BankPaymentRequest.class), any(UUID.class));
    verify(paymentMetrics).record(PaymentStatus.REJECTED);
  }

  @Test
  @DisplayName("Should answer 422 Rejected without the bank when the idempotency key is blank")
  void shouldAnswer422RejectedWithoutBankWhenIdempotencyKeyIsBlank() throws Exception {
    mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, "   ")
            .contentType(MediaType.APPLICATION_JSON).content(validRequest(100)))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()))
        .andExpect(jsonPath("$.errors[0].field").value("idempotencyKey"));
    verify(bankClient, never()).authorize(any(BankPaymentRequest.class), any(UUID.class));
  }

  @Test
  @DisplayName("Should answer the same payment once more when the key and body repeat")
  void shouldAnswerSamePaymentOnceMoreWhenKeyAndBodyRepeat() throws Exception {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenReturn(new BankPaymentResponse(true, "code"));
    String key = UUID.randomUUID().toString();

    String first = mvc.perform(MockMvcRequestBuilders.post("/authorize")
            .header(IDEMPOTENCY_KEY, key)
            .contentType(MediaType.APPLICATION_JSON).content(validRequest(100)))
        .andExpect(status().isCreated())
        .andReturn().getResponse().getContentAsString();
    mvc.perform(MockMvcRequestBuilders.post("/authorize").header(IDEMPOTENCY_KEY, key)
            .contentType(MediaType.APPLICATION_JSON).content(validRequest(100)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(JsonPath.<String>read(first, "$.id")));
    verify(bankClient, times(1)).authorize(any(BankPaymentRequest.class), any(UUID.class));
  }

  @Test
  @DisplayName("Should answer 422 Rejected when the key repeats with a different body")
  void shouldAnswer422RejectedWhenKeyRepeatsWithDifferentBody() throws Exception {
    when(bankClient.authorize(any(BankPaymentRequest.class), any(UUID.class)))
        .thenReturn(new BankPaymentResponse(true, "code"));
    String key = UUID.randomUUID().toString();
    mvc.perform(MockMvcRequestBuilders.post("/authorize").header(IDEMPOTENCY_KEY, key)
            .contentType(MediaType.APPLICATION_JSON).content(validRequest(100)))
        .andExpect(status().isCreated());

    mvc.perform(MockMvcRequestBuilders.post("/authorize").header(IDEMPOTENCY_KEY, key)
            .contentType(MediaType.APPLICATION_JSON).content(validRequest(200)))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.errors[0].field").value("idempotencyKey"))
        .andExpect(jsonPath("$.errors[0].errorCode").value("idempotencyKeyInvalid"));
  }

  private static String validRequest(long amount) {
    return """
        {
          "cardNumber": "2222405343248877",
          "expiry": { "month": 4, "year": 2099 },
          "amount": { "value": %d, "currency": "GBP" },
          "cvv": "123"
        }
        """.formatted(amount);
  }
}
