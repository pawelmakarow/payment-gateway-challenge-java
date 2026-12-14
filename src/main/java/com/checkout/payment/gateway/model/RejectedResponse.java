package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import java.util.List;

public class RejectedResponse implements AuthorizeResponse {
  private final List<FieldError> errors;

  public RejectedResponse(List<FieldError> errors) {
    this.errors = errors;
  }

  public PaymentStatus getStatus() {
    return PaymentStatus.REJECTED;
  }

  public List<FieldError> getErrors() {
    return errors;
  }

  @Override
  public String toString() {
    return "RejectedResponse{" +
        "errors=" + errors +
        '}';
  }

  public static class FieldError {
    private final String field;
    private final String errorCode;
    private final String errorMessage;

    public FieldError(String field, String errorCode, String errorMessage) {
      this.field = field;
      this.errorCode = errorCode;
      this.errorMessage = errorMessage;
    }

    public String getField() {
      return field;
    }

    public String getErrorCode() {
      return errorCode;
    }

    public String getErrorMessage() {
      return errorMessage;
    }

    @Override
    public String toString() {
      return "FieldError{" +
          "field='" + field + '\'' +
          ", errorCode='" + errorCode + '\'' +
          ", errorMessage='" + errorMessage + '\'' +
          '}';
    }
  }
}
