package com.checkout.payment.gateway.validator;

import com.checkout.payment.gateway.enums.SupportedCurrency;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import org.springframework.stereotype.Component;
import java.time.DateTimeException;
import java.time.YearMonth;

@Component
public class PostPaymentRequestValidator {

  public boolean validatePostPaymentRequest(PostPaymentRequest request) {
    return request != null
        && isValidCardNumber(request.getCardNumber())
        && isValidExpiry(request.getExpiryMonth(), request.getExpiryYear())
        && isValidCurrency(request.getCurrency())
        && isValidAmount(request.getAmount())
        && isValidCvv(request.getCvv());
  }

  public boolean isValidCardNumber(String cardNumber) {
    if (cardNumber == null || cardNumber.isBlank())
      return false;

    if (cardNumber.length() < 14 || cardNumber.length() > 19)
      return false;

    return cardNumber.chars().allMatch(Character::isDigit);
  }

  public boolean isValidExpiry(Integer expiryMonth, Integer expiryYear) {
    if (expiryMonth == null || expiryYear == null)
      return false;

    if (expiryMonth < 1 || expiryMonth > 12)
      return false;

    try {
      return YearMonth.of(expiryYear, expiryMonth).isAfter(YearMonth.now());
    } catch (DateTimeException e) {
      return false;
    }
  }

  public boolean isValidCurrency(String currency) {
    if (currency == null || currency.isBlank())
      return false;

    if (currency.length() != 3)
      return false;

    try {
      SupportedCurrency.valueOf(currency.trim().toUpperCase());
      return true;
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  public boolean isValidAmount(Integer amount) {
    return amount != null && amount > 0;
  }

  public boolean isValidCvv(String cvv) {
    if (cvv == null || cvv.isBlank())
      return false;

    if (cvv.length() < 3 || cvv.length() > 4)
      return false;

    return cvv.chars().allMatch(Character::isDigit);
  }
}
