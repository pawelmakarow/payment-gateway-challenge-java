package com.checkout.payment.gateway.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.checkout.payment.gateway.model.card.CardCvv;
import com.checkout.payment.gateway.model.card.CardExpiry;
import com.checkout.payment.gateway.model.card.CardNumber;
import com.checkout.payment.gateway.model.money.Amount;
import com.checkout.payment.gateway.model.money.Currency;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.YearMonth;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "payment.currencies=CHF,jpy")
class PostPaymentRequestValidationTest {

  private static final String CARD_NUMBER = "1111111111111111";
  private static final String CVV = "123";

  @Autowired
  private Validator validator;

  @Test
  @DisplayName("Should accept the request when every field is valid")
  void shouldAcceptRequestWhenEveryFieldIsValid() {
    assertThat(invalidFields(validRequest())).isEmpty();
  }

  @Test
  @DisplayName("Should accept the expiry when it is the current month")
  void shouldAcceptExpiryWhenItIsCurrentMonth() {
    YearMonth now = YearMonth.now();
    PostPaymentRequest request = validRequest();
    request.setExpiry(new CardExpiry(now.getMonthValue(), now.getYear()));

    assertThat(invalidFields(request)).isEmpty();
  }

  @Test
  @DisplayName("Should reject the card number when it is less than 14 digits")
  void shouldRejectCardNumberWhenLessThanFourteenDigits() {
    PostPaymentRequest request = validRequest();
    request.setCardNumber(new CardNumber("11111111"));

    assertThat(invalidFields(request)).containsExactly("cardNumber");
  }

  @Test
  @DisplayName("Should reject the card number when it is longer than 19 digits")
  void shouldRejectCardNumberWhenLongerThanNineteenDigits() {
    PostPaymentRequest request = validRequest();
    request.setCardNumber(new CardNumber("11111111111111111111"));

    assertThat(invalidFields(request)).containsExactly("cardNumber");
  }

  @Test
  @DisplayName("Should reject the expiry when the month is outside 1 to 12")
  void shouldRejectExpiryWhenMonthIsOutsideRange() {
    PostPaymentRequest request = validRequest();
    request.setExpiry(new CardExpiry(13, 2099));

    assertThat(invalidFields(request)).containsExactly("expiry");
  }

  @Test
  @DisplayName("Should reject the expiry when it is in the past")
  void shouldRejectExpiryWhenItIsInThePast() {
    YearMonth lastMonth = YearMonth.now().minusMonths(1);
    PostPaymentRequest request = validRequest();
    request.setExpiry(new CardExpiry(lastMonth.getMonthValue(), lastMonth.getYear()));

    assertThat(invalidFields(request)).containsExactly("expiry");
  }

  @Test
  @DisplayName("Should accept the currency when it is in the configured list")
  void shouldAcceptCurrencyWhenInConfiguredList() {
    PostPaymentRequest request = validRequest();
    request.setAmount(new Amount(100L, new Currency("JPY")));

    assertThat(invalidFields(request)).isEmpty();
  }

  @Test
  @DisplayName("Should reject the currency when it is not in the configured list")
  void shouldRejectCurrencyWhenNotInConfiguredList() {
    PostPaymentRequest request = validRequest();
    request.setAmount(new Amount(100L, new Currency("GBP")));

    assertThat(invalidFields(request)).containsExactly("amount");
    assertThat(messages(request)).containsExactly("Unsupported currency: GBP");
  }

  @Test
  @DisplayName("Should return the currency as sent when it is an expression")
  void shouldReturnCurrencyAsSentWhenItIsExpression() {
    PostPaymentRequest request = validRequest();
    request.setAmount(new Amount(100L, new Currency("${1+1}")));

    assertThat(messages(request)).containsExactly("Unsupported currency: ${1+1}");
  }

  @Test
  @DisplayName("Should accept the currency when it is sent in lower case")
  void shouldAcceptCurrencyWhenSentInLowerCase() {
    PostPaymentRequest request = validRequest();
    request.setAmount(new Amount(100L, new Currency("chf")));

    assertThat(invalidFields(request)).isEmpty();
    assertThat(request.getAmount().getCurrency().getCode()).isEqualTo("CHF");
  }

  @Test
  @DisplayName("Should reject the amount when it is negative")
  void shouldRejectAmountWhenNegative() {
    PostPaymentRequest request = validRequest();
    request.setAmount(new Amount(-1L, new Currency("CHF")));

    assertThat(invalidFields(request)).containsExactly("amount");
  }

  @Test
  @DisplayName("Should accept the amount when it is zero")
  void shouldAcceptAmountWhenZero() {
    PostPaymentRequest request = validRequest();
    request.setAmount(new Amount(0L, new Currency("CHF")));

    assertThat(invalidFields(request)).isEmpty();
  }

  @Test
  @DisplayName("Should reject the amount when its currency is missing")
  void shouldRejectAmountWhenCurrencyIsMissing() {
    PostPaymentRequest request = validRequest();
    request.setAmount(new Amount(100L, null));

    assertThat(invalidFields(request)).containsExactly("amount");
  }

  @Test
  @DisplayName("Should reject the CVV when it is not 3 or 4 digits")
  void shouldRejectCvvWhenNotThreeOrFourDigits() {
    PostPaymentRequest request = validRequest();
    request.setCvv(new CardCvv("12"));

    assertThat(invalidFields(request)).containsExactly("cvv");
  }

  @Test
  @DisplayName("Should report every missing field when the request is empty")
  void shouldReportEveryMissingFieldWhenRequestIsEmpty() {
    assertThat(invalidFields(new PostPaymentRequest()))
        .containsExactlyInAnyOrder("cardNumber", "expiry", "amount", "cvv");
  }

  @Test
  @DisplayName("Should not reveal the card number or the CVV when a message is built")
  void shouldNotRevealCardNumberOrCvvWhenMessageIsBuilt() {
    PostPaymentRequest request = validRequest();
    request.setCardNumber(new CardNumber(CARD_NUMBER + "12345"));
    request.setCvv(new CardCvv(CVV + "45"));

    assertThat(messages(request)).hasSize(2)
        .noneMatch(message -> message.contains(CARD_NUMBER) || message.contains(CVV));
  }

  private Set<String> messages(PostPaymentRequest request) {
    return validator.validate(request).stream()
        .map(ConstraintViolation::getMessage)
        .collect(Collectors.toSet());
  }

  private Set<String> invalidFields(PostPaymentRequest request) {
    return validator.validate(request).stream()
        .map(violation -> violation.getPropertyPath().toString().split("\\.")[0])
        .collect(Collectors.toSet());
  }

  private static PostPaymentRequest validRequest() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(new CardNumber(CARD_NUMBER));
    request.setExpiry(new CardExpiry(4, 2099));
    request.setAmount(new Amount(100L, new Currency("CHF")));
    request.setCvv(new CardCvv(CVV));
    return request;
  }
}
