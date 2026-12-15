package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import java.util.List;
import lombok.Value;

@Value
public class RejectedResponse implements AuthorizeResponse {
  PaymentStatus status = PaymentStatus.REJECTED;
  List<FieldError> errors;

  @Value
  public static class FieldError {
    String field;
    String errorCode;
    String errorMessage;
  }
}
