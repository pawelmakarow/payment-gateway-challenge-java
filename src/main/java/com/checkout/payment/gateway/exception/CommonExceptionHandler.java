package com.checkout.payment.gateway.exception;

import com.checkout.payment.gateway.client.BankUnavailableException;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.metrics.PaymentMetrics;
import com.checkout.payment.gateway.model.PaymentErrorResponse;
import com.checkout.payment.gateway.model.RejectedResponse;
import com.checkout.payment.gateway.model.RejectedResponse.FieldError;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class CommonExceptionHandler {

  private final PaymentMetrics paymentMetrics;

  public CommonExceptionHandler(PaymentMetrics paymentMetrics) {
    this.paymentMetrics = paymentMetrics;
  }

  @ExceptionHandler(PaymentNotFoundException.class)
  public ResponseEntity<Void> handlePaymentNotFound(PaymentNotFoundException ex) {
    return ResponseEntity.notFound().build();
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<RejectedResponse> handleInvalidRequest(
      MethodArgumentNotValidException ex) {
    List<FieldError> errors = ex.getFieldErrors().stream()
        .map(CommonExceptionHandler::toFieldError)
        .toList();
    paymentMetrics.record(PaymentStatus.REJECTED);
    return ResponseEntity.unprocessableEntity().body(new RejectedResponse(errors));
  }

  @ExceptionHandler(MismatchedInputException.class)
  public ResponseEntity<RejectedResponse> handleWrongType(MismatchedInputException ex)
      throws MismatchedInputException {
    if (ex.getPath().isEmpty()) {
      throw ex;
    }
    String field = ex.getPath().get(0).getFieldName();
    paymentMetrics.record(PaymentStatus.REJECTED);
    return ResponseEntity.unprocessableEntity().body(new RejectedResponse(List.of(
        new FieldError(field, field + "Invalid", "Value has the wrong type"))));
  }

  @ExceptionHandler(InvalidIdempotencyKeyException.class)
  public ResponseEntity<RejectedResponse> handleInvalidIdempotencyKey(
      InvalidIdempotencyKeyException ex) {
    paymentMetrics.record(PaymentStatus.REJECTED);
    return ResponseEntity.unprocessableEntity().body(new RejectedResponse(List.of(
        new FieldError("idempotencyKey", "idempotencyKeyInvalid", ex.getMessage()))));
  }

  @ExceptionHandler(BankUnavailableException.class)
  public ResponseEntity<PaymentErrorResponse> handleBankUnavailable(BankUnavailableException ex) {
    paymentMetrics.record(PaymentStatus.ERROR);
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new PaymentErrorResponse(
        "bankUnavailable", "The bank is unavailable, try again later"));
  }

  private static FieldError toFieldError(org.springframework.validation.FieldError error) {
    String field = error.getField().split("\\.")[0];
    return new FieldError(field, field + "Invalid", error.getDefaultMessage());
  }
}
