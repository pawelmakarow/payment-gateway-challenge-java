package com.checkout.payment.gateway.exception;

import com.checkout.payment.gateway.model.RejectedResponse;
import com.checkout.payment.gateway.model.RejectedResponse.FieldError;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

  private static FieldError toFieldError(org.springframework.validation.FieldError error) {
    String field = error.getField().split("\\.")[0];
    return new FieldError(field, field + "Invalid", error.getDefaultMessage());
  }
}
