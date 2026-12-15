package com.checkout.payment.gateway.model.money;

import com.checkout.payment.gateway.validation.SupportedCurrency;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.io.Serializable;
import lombok.Value;

@Value
public class Amount implements Serializable {
  @NotNull(message = "Amount value is required")
  @PositiveOrZero(message = "Amount must not be negative")
  Long value;
  @NotNull(message = "Currency is required")
  @SupportedCurrency
  Currency currency;

  @Override
  public String toString() {
    return value + " " + currency;
  }
}
