package com.checkout.payment.gateway.exception;

public class InvalidIdempotencyKeyException extends BusinessException {

  public InvalidIdempotencyKeyException(String message) {
    super(message);
  }
}
