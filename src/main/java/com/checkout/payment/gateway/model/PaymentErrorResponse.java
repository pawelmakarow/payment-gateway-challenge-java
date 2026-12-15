package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import lombok.Value;

@Value
public class PaymentErrorResponse implements AuthorizeResponse {
  PaymentStatus status = PaymentStatus.ERROR;
  String errorCode;
  String errorMessage;
}
