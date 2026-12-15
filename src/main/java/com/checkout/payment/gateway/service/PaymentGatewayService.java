package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.client.BankPaymentRequest;
import com.checkout.payment.gateway.client.BankPaymentResponse;
import com.checkout.payment.gateway.client.BankTimeoutException;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.metrics.PaymentMetrics;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentGatewayService {

  private final PaymentsRepository paymentsRepository;
  private final BankClient bankClient;
  private final IdempotencyKeysService idempotencyKeysService;
  private final PaymentMetrics paymentMetrics;

  public PostPaymentResponse getPaymentById(UUID id) {
    LOG.debug("Requesting access to to payment with ID {}", id);
    return paymentsRepository.get(id).orElseThrow(() -> new PaymentNotFoundException(id));
  }

  public PostPaymentResponse processPayment(PostPaymentRequest paymentRequest,
      String idempotencyKey) {
    UUID paymentId = idempotencyKeysService.paymentIdFor(idempotencyKey, paymentRequest);
    Optional<PostPaymentResponse> saved = paymentsRepository.get(paymentId);
    if (saved.isPresent() && saved.get().getStatus() != PaymentStatus.UNKNOWN) {
      LOG.debug("Payment {} is replayed as {}", paymentId, saved.get().getStatus());
      return saved.get();
    }

    PaymentStatus status = authorize(paymentRequest, paymentId);
    PostPaymentResponse payment = PostPaymentResponse.builder()
        .id(paymentId)
        .status(status)
        .cardNumberLastFour(paymentRequest.getCardNumber().getLastFour())
        .expiryMonth(paymentRequest.getExpiry().getMonth())
        .expiryYear(paymentRequest.getExpiry().getYear())
        .amount(paymentRequest.getAmount())
        .build();
    PostPaymentResponse stored = paymentsRepository.add(payment);
    if (stored == payment) {
      paymentMetrics.record(stored.getStatus());
    }

    LOG.debug("Payment {} is {}", stored.getId(), stored.getStatus());
    return stored;
  }

  private PaymentStatus authorize(PostPaymentRequest paymentRequest, UUID paymentId) {
    try {
      BankPaymentResponse bankResponse =
          bankClient.authorize(BankPaymentRequest.from(paymentRequest), paymentId);
      return bankResponse.isAuthorized() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED;
    } catch (BankTimeoutException e) {
      LOG.warn("Payment {} is unknown: {}", paymentId, e.getMessage());
      return PaymentStatus.UNKNOWN;
    }
  }
}
