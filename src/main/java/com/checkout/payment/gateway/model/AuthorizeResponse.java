package com.checkout.payment.gateway.model;

import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    oneOf = {PostPaymentResponse.class, RejectedResponse.class, PaymentErrorResponse.class},
    discriminatorProperty = "status",
    discriminatorMapping = {
        @DiscriminatorMapping(value = "Authorized", schema = PostPaymentResponse.class),
        @DiscriminatorMapping(value = "Declined", schema = PostPaymentResponse.class),
        @DiscriminatorMapping(value = "Unknown", schema = PostPaymentResponse.class),
        @DiscriminatorMapping(value = "Rejected", schema = RejectedResponse.class),
        @DiscriminatorMapping(value = "Error", schema = PaymentErrorResponse.class)
    })
public interface AuthorizeResponse {
}
