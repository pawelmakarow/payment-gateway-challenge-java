package com.checkout.payment.gateway.configuration;

import com.checkout.payment.gateway.model.money.Currency;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment")
public class PaymentProperties {

  private Set<Currency> currencies;

  public Set<Currency> getCurrencies() {
    return currencies;
  }

  public void setCurrencies(Set<Currency> currencies) {
    this.currencies = currencies;
  }
}
