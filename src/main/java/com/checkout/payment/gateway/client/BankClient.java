package com.checkout.payment.gateway.client;

import java.net.SocketTimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class BankClient {

  private final RestTemplate restTemplate;
  private final String paymentsUrl;

  public BankClient(RestTemplate restTemplate, @Value("${bank.url}") String bankUrl) {
    this.restTemplate = restTemplate;
    this.paymentsUrl = bankUrl + "/payments";
  }

  public BankPaymentResponse authorize(BankPaymentRequest request) {
    try {
      return restTemplate.postForObject(paymentsUrl, request, BankPaymentResponse.class);
    } catch (ResourceAccessException e) {
      if (e.getCause() instanceof SocketTimeoutException) {
        throw new BankTimeoutException("The bank did not answer in time", e);
      }
      throw new BankUnavailableException("The bank could not be reached", e);
    } catch (RestClientException e) {
      throw new BankUnavailableException("The bank answered with an error", e);
    }
  }
}
