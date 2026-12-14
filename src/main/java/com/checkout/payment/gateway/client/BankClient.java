package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.metrics.BankCallOutcome;
import com.checkout.payment.gateway.metrics.PaymentMetrics;
import com.checkout.payment.gateway.service.IdempotencyKeysService;
import java.net.SocketTimeoutException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class BankClient {

  static final String IDEMPOTENCY_KEY = "Idempotency-Key";

  private final RestTemplate restTemplate;
  private final IdempotencyKeysService idempotencyKeysService;
  private final PaymentMetrics paymentMetrics;
  private final String paymentsUrl;

  public BankClient(RestTemplate restTemplate, IdempotencyKeysService idempotencyKeysService,
      PaymentMetrics paymentMetrics, @Value("${bank.url}") String bankUrl) {
    this.restTemplate = restTemplate;
    this.idempotencyKeysService = idempotencyKeysService;
    this.paymentMetrics = paymentMetrics;
    this.paymentsUrl = bankUrl + "/payments";
  }

  public BankPaymentResponse authorize(BankPaymentRequest request, UUID paymentId) {
    HttpHeaders headers = new HttpHeaders();
    headers.set(IDEMPOTENCY_KEY, idempotencyKeysService.keyFor(paymentId).toString());
    BankPaymentResponse response;
    try {
      response = restTemplate.postForObject(paymentsUrl, new HttpEntity<>(request, headers),
          BankPaymentResponse.class);
    } catch (ResourceAccessException e) {
      if (e.getCause() instanceof SocketTimeoutException) {
        paymentMetrics.recordBankCall(BankCallOutcome.TIMEOUT);
        throw new BankTimeoutException("The bank did not answer in time", e);
      }
      paymentMetrics.recordBankCall(BankCallOutcome.UNAVAILABLE);
      throw new BankUnavailableException("The bank could not be reached", e);
    } catch (RestClientException e) {
      paymentMetrics.recordBankCall(BankCallOutcome.UNAVAILABLE);
      throw new BankUnavailableException("The bank answered with an error", e);
    }
    paymentMetrics.recordBankCall(
        response.isAuthorized() ? BankCallOutcome.AUTHORIZED : BankCallOutcome.DECLINED);
    return response;
  }
}
