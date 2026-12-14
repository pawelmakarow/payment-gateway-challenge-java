package com.checkout.payment.gateway.model.card;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;

@Schema(type = "string", example = "123")
public final class CardCvv implements Serializable {
  @Pattern(regexp = "\\d{3,4}", message = "CVV must be 3 or 4 digits")
  private final String value;

  @JsonCreator
  public CardCvv(String value) {
    this.value = value;
  }

  @JsonValue
  public String getValue() {
    return value;
  }

  @Override
  public String toString() {
    return "***";
  }
}
