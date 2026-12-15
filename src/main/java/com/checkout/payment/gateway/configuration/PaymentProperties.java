package com.checkout.payment.gateway.configuration;

import com.checkout.payment.gateway.model.money.Currency;
import java.time.Duration;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "payment")
public class PaymentProperties {

  private Set<Currency> currencies;
  private Duration idempotencyTtl;
}
