package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Currency;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class BankPaymentRequest {
  CardNumber cardNumber;
  String expiryDate;
  Currency currency;
  long amount;
  CardCvv cvv;

  public static BankPaymentRequest from(PostPaymentRequest request) {
    return new BankPaymentRequest(
        request.getCardNumber(),
        String.format("%02d/%d", request.getExpiry().getMonth(), request.getExpiry().getYear()),
        request.getAmount().getCurrency(),
        request.getAmount().getValue(),
        request.getCvv());
  }
}
