package com.checkout.payment.gateway.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;

@Schema(type = "string", example = "1111111111111111")
public final class CardNumber implements Serializable {
  private final String value;

  @JsonCreator
  public CardNumber(String value) {
    this.value = value;
  }

  @JsonValue
  public String getValue() {
    return value;
  }

  @Override
  public String toString() {
    if (value == null || value.length() < 4) {
      return "****";
    }
    return "****" + value.substring(value.length() - 4);
  }
}
