package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.money.Amount;
import java.util.UUID;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PostPaymentResponse implements AuthorizeResponse {
  UUID id;
  PaymentStatus status;
  String cardNumberLastFour;
  int expiryMonth;
  int expiryYear;
  Amount amount;
}
