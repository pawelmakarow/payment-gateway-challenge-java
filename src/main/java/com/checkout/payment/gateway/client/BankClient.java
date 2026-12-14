package com.checkout.payment.gateway.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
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
    return restTemplate.postForObject(paymentsUrl, request, BankPaymentResponse.class);
  }
}
