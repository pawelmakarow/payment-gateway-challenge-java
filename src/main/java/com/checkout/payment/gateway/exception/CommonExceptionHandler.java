package com.checkout.payment.gateway.exception;

import com.checkout.payment.gateway.client.BankUnavailableException;
import com.checkout.payment.gateway.model.PaymentErrorResponse;
import com.checkout.payment.gateway.model.RejectedResponse;
import com.checkout.payment.gateway.model.RejectedResponse.FieldError;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class CommonExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(CommonExceptionHandler.class);

  @ExceptionHandler(EventProcessingException.class)
  public ResponseEntity<Void> handleException(EventProcessingException ex) {
    LOG.error("Exception happened", ex);
    return ResponseEntity.notFound().build();
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<RejectedResponse> handleInvalidRequest(
      MethodArgumentNotValidException ex) {
    List<FieldError> errors = ex.getFieldErrors().stream()
        .map(CommonExceptionHandler::toFieldError)
        .toList();
    return ResponseEntity.unprocessableEntity().body(new RejectedResponse(errors));
  }

  @ExceptionHandler(InvalidIdempotencyKeyException.class)
  public ResponseEntity<RejectedResponse> handleInvalidIdempotencyKey(
      InvalidIdempotencyKeyException ex) {
    return ResponseEntity.unprocessableEntity().body(new RejectedResponse(List.of(
        new FieldError("idempotencyKey", "idempotencyKeyInvalid", ex.getMessage()))));
  }

  @ExceptionHandler(BankUnavailableException.class)
  public ResponseEntity<PaymentErrorResponse> handleBankUnavailable(BankUnavailableException ex) {
    LOG.warn("Bank unavailable: {}", ex.getMessage());
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new PaymentErrorResponse(
        "bankUnavailable", "The bank is unavailable, try again later"));
  }

  private static FieldError toFieldError(org.springframework.validation.FieldError error) {
    String field = error.getField().split("\\.")[0];
    return new FieldError(field, field + "Invalid", error.getDefaultMessage());
  }
}
