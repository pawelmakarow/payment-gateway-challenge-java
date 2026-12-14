package com.checkout.payment.gateway.model.card;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import java.io.Serializable;

@Schema(type = "string", example = "1111111111111111")
public final class CardNumber implements Serializable {
  @Pattern(regexp = "\\d{14,19}", message = "Card number must be 14 to 19 digits")
  private final String value;

  @JsonCreator
  public CardNumber(String value) {
    this.value = value;
  }

  @JsonValue
  public String getValue() {
    return value;
  }

  public String getLastFour() {
    if (value == null || value.length() < 4) {
      return null;
    }
    return value.substring(value.length() - 4);
  }

  @Override
  public String toString() {
    String lastFour = getLastFour();
    return lastFour == null ? "****" : "****" + lastFour;
  }
}
