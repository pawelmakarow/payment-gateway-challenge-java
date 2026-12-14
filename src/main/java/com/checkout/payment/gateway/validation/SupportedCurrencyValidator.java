package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.configuration.PaymentProperties;
import com.checkout.payment.gateway.model.money.Currency;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.hibernate.validator.constraintvalidation.HibernateConstraintValidatorContext;

public class SupportedCurrencyValidator
    implements ConstraintValidator<SupportedCurrency, Currency> {

  private final PaymentProperties properties;

  public SupportedCurrencyValidator(PaymentProperties properties) {
    this.properties = properties;
  }

  @Override
  public boolean isValid(Currency currency, ConstraintValidatorContext context) {
    if (currency == null || properties.getCurrencies().contains(currency)) {
      return true;
    }
    context.unwrap(HibernateConstraintValidatorContext.class)
        .addMessageParameter("currency", currency.getCode());
    context.disableDefaultConstraintViolation();
    context.buildConstraintViolationWithTemplate("Unsupported currency: {currency}")
        .addConstraintViolation();
    return false;
  }
}
