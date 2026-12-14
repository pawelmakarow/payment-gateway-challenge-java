package com.checkout.payment.gateway.client;

public class BankTimeoutException extends RuntimeException {

  public BankTimeoutException(String message, Throwable cause) {
    super(message, cause);
  }
}
