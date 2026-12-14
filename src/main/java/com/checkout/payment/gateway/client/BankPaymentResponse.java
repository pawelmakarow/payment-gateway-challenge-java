package com.checkout.payment.gateway.client;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class BankPaymentResponse {
  private final boolean authorized;
  private final String authorizationCode;

  @JsonCreator
  public BankPaymentResponse(@JsonProperty("authorized") boolean authorized,
      @JsonProperty("authorization_code") String authorizationCode) {
    this.authorized = authorized;
    this.authorizationCode = authorizationCode;
  }

  public boolean isAuthorized() {
    return authorized;
  }

  public String getAuthorizationCode() {
    return authorizationCode;
  }

  @Override
  public String toString() {
    return "BankPaymentResponse{" +
        "authorized=" + authorized +
        ", authorizationCode='" + authorizationCode + '\'' +
        '}';
  }
}
