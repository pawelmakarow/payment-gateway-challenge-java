package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class PostPaymentRequest implements Serializable {

  @NotNull(message = "Card number is required")
  @Valid
  private CardNumber cardNumber;
  @NotNull(message = "Expiry is required")
  @Valid
  private CardExpiry expiry;
  @NotNull(message = "Amount is required")
  @Valid
  private Amount amount;
  @NotNull(message = "CVV is required")
  @Valid
  private CardCvv cvv;
}
