package com.checkout.payment.gateway.util;

public class PaymentProcessUtil {

  public static Integer getCardNumberLastFour(String cardNumber) {
    if (cardNumber == null || cardNumber.length() < 4) {
      return null;
    }
    String lastFourStr = cardNumber.substring(cardNumber.length() - 4);

    if (!lastFourStr.chars().allMatch(Character::isDigit)) {
      return null;
    }

    return Integer.valueOf(lastFourStr);
  }
}
