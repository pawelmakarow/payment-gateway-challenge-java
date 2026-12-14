package com.checkout.payment.gateway.controller;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.InvalidIdempotencyKeyException;
import com.checkout.payment.gateway.model.AuthorizeResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController("api")
public class PaymentGatewayController {

  private final PaymentGatewayService paymentGatewayService;

  public PaymentGatewayController(PaymentGatewayService paymentGatewayService) {
    this.paymentGatewayService = paymentGatewayService;
  }

  @GetMapping("/payment/{id}")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "The saved payment",
          content = @Content(schema = @Schema(implementation = PostPaymentResponse.class))),
      @ApiResponse(responseCode = "404", description = "No payment with this id",
          content = @Content)
  })
  public ResponseEntity<PostPaymentResponse> getPostPaymentEventById(@PathVariable UUID id) {
    return new ResponseEntity<>(paymentGatewayService.getPaymentById(id), HttpStatus.OK);
  }

  @PostMapping("/authorize")
  @ApiResponses({
      @ApiResponse(responseCode = "201",
          description = "Authorized or Declined by the bank, or replayed for the same key and body",
          content = @Content(schema = @Schema(implementation = AuthorizeResponse.class))),
      @ApiResponse(responseCode = "202",
          description = "Unknown: the bank did not answer in time; the payment is stored",
          content = @Content(schema = @Schema(implementation = AuthorizeResponse.class))),
      @ApiResponse(responseCode = "422",
          description = "Rejected: the request or its Idempotency-Key is invalid; "
              + "the bank is not called",
          content = @Content(schema = @Schema(implementation = AuthorizeResponse.class))),
      @ApiResponse(responseCode = "503",
          description = "Error: the bank is unavailable; nothing is charged",
          content = @Content(schema = @Schema(implementation = AuthorizeResponse.class)))
  })
  public ResponseEntity<AuthorizeResponse> authorize(
      @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
      @Valid @RequestBody PostPaymentRequest paymentRequest) {
    if (!StringUtils.hasText(idempotencyKey)) {
      throw new InvalidIdempotencyKeyException("Idempotency key is required");
    }
    PostPaymentResponse payment =
        paymentGatewayService.processPayment(paymentRequest, idempotencyKey);
    HttpStatus status = payment.getStatus() == PaymentStatus.UNKNOWN
        ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return new ResponseEntity<>(payment, status);
  }
}
