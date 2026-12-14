package com.checkout.payment.gateway.metrics;

import com.checkout.payment.gateway.enums.PaymentStatus;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.metrics.Meter;
import org.springframework.stereotype.Component;

@Component
public class PaymentMetrics {

  static final AttributeKey<String> STATUS = AttributeKey.stringKey("status");
  static final AttributeKey<String> OUTCOME = AttributeKey.stringKey("outcome");

  private final LongCounter payments;
  private final LongCounter bankCalls;

  public PaymentMetrics() {
    this(GlobalOpenTelemetry.getMeter("payment-gateway"));
  }

  private PaymentMetrics(Meter meter) {
    this(meter.counterBuilder("payments.authorize")
            .setDescription("Payment authorization outcomes")
            .build(),
        meter.counterBuilder("bank.authorize")
            .setDescription("Bank call outcomes")
            .build());
  }

  PaymentMetrics(LongCounter payments, LongCounter bankCalls) {
    this.payments = payments;
    this.bankCalls = bankCalls;
  }

  public void record(PaymentStatus status) {
    payments.add(1, Attributes.of(STATUS, status.getName()));
  }

  public void recordBankCall(BankCallOutcome outcome) {
    bankCalls.add(1, Attributes.of(OUTCOME, outcome.getName()));
  }
}
