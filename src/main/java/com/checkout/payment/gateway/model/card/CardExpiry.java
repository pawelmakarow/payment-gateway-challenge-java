package com.checkout.payment.gateway.model.card;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.Serializable;
import java.time.DateTimeException;
import java.time.YearMonth;
import lombok.Value;

@Value
public class CardExpiry implements Serializable {
  @Min(value = 1, message = "Expiry month must be between 1 and 12")
  @Max(value = 12, message = "Expiry month must be between 1 and 12")
  int month;
  int year;

  @JsonIgnore
  @AssertTrue(message = "Expiry date must not be in the past")
  public boolean isNotExpired() {
    if (month < 1 || month > 12) {
      return true;
    }
    try {
      return !YearMonth.of(year, month).isBefore(YearMonth.now());
    } catch (DateTimeException e) {
      return false;
    }
  }
}
