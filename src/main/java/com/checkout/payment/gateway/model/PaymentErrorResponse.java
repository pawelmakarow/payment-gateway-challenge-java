package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;

public class PaymentErrorResponse implements AuthorizeResponse {
  private final String errorCode;
  private final String errorMessage;

  public PaymentErrorResponse(String errorCode, String errorMessage) {
    this.errorCode = errorCode;
    this.errorMessage = errorMessage;
  }

  public PaymentStatus getStatus() {
    return PaymentStatus.ERROR;
  }

  public String getErrorCode() {
    return errorCode;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  @Override
  public String toString() {
    return "PaymentErrorResponse{" +
        "errorCode='" + errorCode + '\'' +
        ", errorMessage='" + errorMessage + '\'' +
        '}';
  }
}
