package com.checkout.payment.gateway.configuration;

import com.checkout.payment.gateway.model.money.Currency;
import java.time.Duration;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment")
public class PaymentProperties {

  private Set<Currency> currencies;
  private Duration idempotencyTtl;

  public Set<Currency> getCurrencies() {
    return currencies;
  }

  public void setCurrencies(Set<Currency> currencies) {
    this.currencies = currencies;
  }

  public Duration getIdempotencyTtl() {
    return idempotencyTtl;
  }

  public void setIdempotencyTtl(Duration idempotencyTtl) {
    this.idempotencyTtl = idempotencyTtl;
  }
}
