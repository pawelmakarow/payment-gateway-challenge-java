package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

public class PostPaymentRequest implements Serializable {

  @NotNull(message = "Card number is required")
  @Valid
  private CardNumber cardNumber;
  @NotNull(message = "Expiry is required")
  @Valid
  private CardExpiry expiry;
  @NotNull(message = "Amount is required")
  @Valid
  private Amount amount;
  @NotNull(message = "CVV is required")
  @Valid
  private CardCvv cvv;

  public CardNumber getCardNumber() {
    return cardNumber;
  }

  public void setCardNumber(CardNumber cardNumber) {
    this.cardNumber = cardNumber;
  }

  public CardExpiry getExpiry() {
    return expiry;
  }

  public void setExpiry(CardExpiry expiry) {
    this.expiry = expiry;
  }

  public Amount getAmount() {
    return amount;
  }

  public void setAmount(Amount amount) {
    this.amount = amount;
  }

  public CardCvv getCvv() {
    return cvv;
  }

  public void setCvv(CardCvv cvv) {
    this.cvv = cvv;
  }

  @JsonProperty("expiry_date")
  public String getExpiryDate() {
    if (expiry == null) {
      return null;
    }
    return String.format("%d/%d", expiry.getMonth(), expiry.getYear());
  }

  @Override
  public String toString() {
    return "PostPaymentRequest{" +
        "cardNumber=" + cardNumber +
        ", expiry=" + expiry +
        ", amount=" + amount +
        ", cvv=" + cvv +
        '}';
  }
}
