package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.exception.BusinessException;

public class BankUnavailableException extends BusinessException {

  public BankUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
