package com.checkout.payment.gateway.model.money;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.Locale;
import java.util.Objects;

@Schema(type = "string", example = "GBP")
public final class Currency implements Serializable {
  private final String code;

  @JsonCreator
  public Currency(String code) {
    this.code = code == null ? null : code.trim().toUpperCase(Locale.ROOT);
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Currency currency && Objects.equals(code, currency.code);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(code);
  }

  @Override
  public String toString() {
    return code;
  }
}
