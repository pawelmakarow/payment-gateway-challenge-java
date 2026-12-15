package com.checkout.payment.gateway.model.money;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.Locale;
import lombok.EqualsAndHashCode;
import lombok.Getter;

@Getter
@EqualsAndHashCode
@Schema(type = "string", example = "GBP")
public final class Currency implements Serializable {
  @JsonValue
  private final String code;

  @JsonCreator
  public Currency(String code) {
    this.code = code == null ? null : code.trim().toUpperCase(Locale.ROOT);
  }

  @Override
  public String toString() {
    return code;
  }
}
