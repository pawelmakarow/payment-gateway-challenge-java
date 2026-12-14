package com.checkout.payment.gateway.metrics;

import com.checkout.payment.gateway.enums.PaymentStatus;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.LongCounter;
import org.springframework.stereotype.Component;

@Component
public class PaymentMetrics {

  static final AttributeKey<String> STATUS = AttributeKey.stringKey("status");

  private final LongCounter payments;

  public PaymentMetrics() {
    this(GlobalOpenTelemetry.getMeter("payment-gateway")
        .counterBuilder("payments.authorize")
        .setDescription("Payment authorization outcomes")
        .build());
  }

  PaymentMetrics(LongCounter payments) {
    this.payments = payments;
  }

  public void record(PaymentStatus status) {
    payments.add(1, Attributes.of(STATUS, status.getName()));
  }
}
