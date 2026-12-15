package com.checkout.payment.gateway.metrics;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BankCallOutcome {
  AUTHORIZED("Authorized"),
  DECLINED("Declined"),
  TIMEOUT("Timeout"),
  UNAVAILABLE("Unavailable");

  private final String name;
}
