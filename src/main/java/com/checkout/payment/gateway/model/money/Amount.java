package com.checkout.payment.gateway.model.money;

import com.checkout.payment.gateway.validation.SupportedCurrency;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.io.Serializable;
import java.util.Objects;

public final class Amount implements Serializable {
  @NotNull(message = "Amount value is required")
  @PositiveOrZero(message = "Amount must not be negative")
  private final Long value;
  @NotNull(message = "Currency is required")
  @SupportedCurrency
  private final Currency currency;

  @JsonCreator
  public Amount(@JsonProperty("value") Long value, @JsonProperty("currency") Currency currency) {
    this.value = value;
    this.currency = currency;
  }

  public Long getValue() {
    return value;
  }

  public Currency getCurrency() {
    return currency;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Amount amount
        && Objects.equals(value, amount.value) && Objects.equals(currency, amount.currency);
  }

  @Override
  public int hashCode() {
    return Objects.hash(value, currency);
  }

  @Override
  public String toString() {
    return value + " " + currency;
  }
}
