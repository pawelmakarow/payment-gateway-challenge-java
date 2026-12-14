package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.exception.BusinessException;

public class BankTimeoutException extends BusinessException {

  public BankTimeoutException(String message, Throwable cause) {
    super(message, cause);
  }
}
