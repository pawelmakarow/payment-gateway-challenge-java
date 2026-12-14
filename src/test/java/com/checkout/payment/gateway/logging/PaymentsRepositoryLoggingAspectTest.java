package com.checkout.payment.gateway.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class PaymentsRepositoryLoggingAspectTest {

  @Autowired
  private PaymentsRepository paymentsRepository;

  @Test
  @DisplayName("Should log the saved payment when a payment is added")
  void shouldLogSavedPaymentWhenPaymentIsAdded(CapturedOutput output) {
    PostPaymentResponse payment = payment();

    paymentsRepository.add(payment);

    assertThat(output.getOut())
        .contains("INFO")
        .contains("PaymentsRepository.add(..) request: [GetPaymentResponse{id=" + payment.getId())
        .contains("cardNumberLastFour=8877")
        .contains("PaymentsRepository.add(..) response: null");
  }

  @Test
  @DisplayName("Should log the id and an empty result when the payment is not found")
  void shouldLogIdAndEmptyResultWhenPaymentIsNotFound(CapturedOutput output) {
    UUID id = UUID.randomUUID();

    paymentsRepository.get(id);

    assertThat(output.getOut())
        .contains("PaymentsRepository.get(..) request: [" + id + "]")
        .contains("PaymentsRepository.get(..) response: Optional.empty");
  }

  @Test
  @DisplayName("Should log the exception and rethrow it when a repository call fails")
  void shouldLogExceptionAndRethrowItWhenRepositoryCallFails(CapturedOutput output) {
    assertThatThrownBy(() -> paymentsRepository.add(null))
        .isInstanceOf(NullPointerException.class);

    assertThat(output.getOut())
        .contains("ERROR")
        .contains("PaymentsRepository.add(..) failed")
        .contains("java.lang.NullPointerException");
  }

  private static PostPaymentResponse payment() {
    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(UUID.randomUUID());
    payment.setStatus(PaymentStatus.AUTHORIZED);
    payment.setCardNumberLastFour("8877");
    payment.setExpiryMonth(4);
    payment.setExpiryYear(2099);
    payment.setAmount(new Amount(100, new Currency("GBP")));
    return payment;
  }
}
