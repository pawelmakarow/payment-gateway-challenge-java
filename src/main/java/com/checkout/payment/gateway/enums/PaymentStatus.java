package com.checkout.payment.gateway.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PaymentStatus {
  AUTHORIZED("Authorized"),
  DECLINED("Declined"),
  REJECTED("Rejected"),
  UNKNOWN("Unknown"),
  ERROR("Error");

  @JsonValue
  private final String name;
}
