package com.checkout.payment.gateway.metrics;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.checkout.payment.gateway.enums.PaymentStatus;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.LongCounter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PaymentMetricsTest {

  @ParameterizedTest
  @EnumSource(PaymentStatus.class)
  @DisplayName("Should count one payment tagged with its status when an outcome is recorded")
  void shouldCountOnePaymentTaggedWithItsStatusWhenOutcomeIsRecorded(PaymentStatus status) {
    LongCounter payments = mock(LongCounter.class);

    new PaymentMetrics(payments, mock(LongCounter.class)).record(status);

    verify(payments).add(1, Attributes.of(PaymentMetrics.STATUS, status.getName()));
  }

  @ParameterizedTest
  @EnumSource(BankCallOutcome.class)
  @DisplayName("Should count one bank call tagged with its outcome when a bank call is recorded")
  void shouldCountOneBankCallTaggedWithItsOutcomeWhenBankCallIsRecorded(
      BankCallOutcome outcome) {
    LongCounter bankCalls = mock(LongCounter.class);

    new PaymentMetrics(mock(LongCounter.class), bankCalls).recordBankCall(outcome);

    verify(bankCalls).add(1, Attributes.of(PaymentMetrics.OUTCOME, outcome.getName()));
  }

  @Test
  @DisplayName("Should record without failing when no OpenTelemetry agent is attached")
  void shouldRecordWithoutFailingWhenNoOpenTelemetryAgentIsAttached() {
    PaymentMetrics metrics = new PaymentMetrics();

    assertThatCode(() -> {
      metrics.record(PaymentStatus.AUTHORIZED);
      metrics.recordBankCall(BankCallOutcome.AUTHORIZED);
    }).doesNotThrowAnyException();
  }
}
