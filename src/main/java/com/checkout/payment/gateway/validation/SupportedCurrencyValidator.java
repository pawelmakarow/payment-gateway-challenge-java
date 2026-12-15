package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.model.money.Currency;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SupportedCurrencyValidator
    implements ConstraintValidator<SupportedCurrency, Currency> {

  private final PaymentProperties properties;

  public SupportedCurrencyValidator(PaymentProperties properties) {
    this.properties = properties;
  }

  @Override
  public boolean isValid(Currency currency, ConstraintValidatorContext context) {
    return currency == null || properties.getCurrencies().contains(currency);
  }
}
