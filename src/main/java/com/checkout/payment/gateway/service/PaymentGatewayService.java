package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.client.BankClient;
import com.checkout.payment.gateway.client.BankPaymentRequest;
import com.checkout.payment.gateway.client.BankPaymentResponse;
import com.checkout.payment.gateway.client.BankTimeoutException;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.metrics.PaymentMetrics;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentGatewayService {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentGatewayService.class);

  private final PaymentsRepository paymentsRepository;
  private final BankClient bankClient;
  private final IdempotencyKeysService idempotencyKeysService;
  private final PaymentMetrics paymentMetrics;

  public PaymentGatewayService(PaymentsRepository paymentsRepository, BankClient bankClient,
      IdempotencyKeysService idempotencyKeysService, PaymentMetrics paymentMetrics) {
    this.paymentsRepository = paymentsRepository;
    this.bankClient = bankClient;
    this.idempotencyKeysService = idempotencyKeysService;
    this.paymentMetrics = paymentMetrics;
  }

  public PostPaymentResponse getPaymentById(UUID id) {
    LOG.debug("Requesting access to to payment with ID {}", id);
    return paymentsRepository.get(id).orElseThrow(() -> new EventProcessingException("Invalid ID"));
  }

  public PostPaymentResponse processPayment(PostPaymentRequest paymentRequest,
      String idempotencyKey) {
    UUID paymentId = idempotencyKeysService.paymentIdFor(idempotencyKey, paymentRequest);
    Optional<PostPaymentResponse> saved = paymentsRepository.get(paymentId);
    if (saved.isPresent() && saved.get().getStatus() != PaymentStatus.UNKNOWN) {
      LOG.debug("Payment {} is replayed as {}", paymentId, saved.get().getStatus());
      return saved.get();
    }

    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(paymentId);
    payment.setStatus(authorize(paymentRequest, payment.getId()));
    payment.setCardNumberLastFour(paymentRequest.getCardNumber().getLastFour());
    payment.setExpiryMonth(paymentRequest.getExpiry().getMonth());
    payment.setExpiryYear(paymentRequest.getExpiry().getYear());
    payment.setAmount(paymentRequest.getAmount());
    paymentsRepository.add(payment);
    paymentMetrics.record(payment.getStatus());

    LOG.debug("Payment {} is {}", payment.getId(), payment.getStatus());
    return payment;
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
