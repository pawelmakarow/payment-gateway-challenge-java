package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Currency;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class BankPaymentRequest {
  private final CardNumber cardNumber;
  private final String expiryDate;
  private final Currency currency;
  private final long amount;
  private final CardCvv cvv;

  private BankPaymentRequest(CardNumber cardNumber, String expiryDate, Currency currency,
      long amount, CardCvv cvv) {
    this.cardNumber = cardNumber;
    this.expiryDate = expiryDate;
    this.currency = currency;
    this.amount = amount;
    this.cvv = cvv;
  }

  public static BankPaymentRequest from(PostPaymentRequest request) {
    return new BankPaymentRequest(
        request.getCardNumber(),
        String.format("%02d/%d", request.getExpiry().getMonth(), request.getExpiry().getYear()),
        request.getAmount().getCurrency(),
        request.getAmount().getValue(),
        request.getCvv());
  }

  @JsonProperty("card_number")
  public CardNumber getCardNumber() {
    return cardNumber;
  }

  @JsonProperty("expiry_date")
  public String getExpiryDate() {
    return expiryDate;
  }

  @JsonProperty("currency")
  public Currency getCurrency() {
    return currency;
  }

  @JsonProperty("amount")
  public long getAmount() {
    return amount;
  }

  @JsonProperty("cvv")
  public CardCvv getCvv() {
    return cvv;
  }

  @Override
  public String toString() {
    return "BankPaymentRequest{" +
        "cardNumber=" + cardNumber +
        ", expiryDate='" + expiryDate + '\'' +
        ", currency=" + currency +
        ", amount=" + amount +
        ", cvv=" + cvv +
        '}';
  }
}
