package com.checkout.payment.gateway.metrics;

public enum BankCallOutcome {
  AUTHORIZED("Authorized"),
  DECLINED("Declined"),
  TIMEOUT("Timeout"),
  UNAVAILABLE("Unavailable");

  private final String name;

  BankCallOutcome(String name) {
    this.name = name;
  }

  public String getName() {
    return name;
  }
}
