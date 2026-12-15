package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.model.money.Currency;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class SupportedCurrencyValidator
    implements ConstraintValidator<SupportedCurrency, Currency> {

  private final PaymentProperties properties;

  @Override
  public boolean isValid(Currency currency, ConstraintValidatorContext context) {
    return currency == null || properties.getCurrencies().contains(currency);
  }
}
