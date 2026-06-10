package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.exception.BankServiceUnavailableException;
import com.checkout.payment.gateway.model.BankPostPaymentRequest;
import com.checkout.payment.gateway.model.BankPostPaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class BankClientSimulator {

  private static final Logger LOG = LoggerFactory.getLogger(BankClientSimulator.class);

  private final RestTemplate restTemplate;

  private final String paymentSimulator;

  public BankClientSimulator(RestTemplate restTemplate,
      @Value("${payment.simulator}") String paymentSimulator) {
    this.restTemplate = restTemplate;
    this.paymentSimulator = paymentSimulator;
  }

  public BankPostPaymentResponse processPayment(BankPostPaymentRequest bankPostPaymentRequest) {
    try {
      LOG.info("Calling Bank simulator with {}", bankPostPaymentRequest);

      BankPostPaymentResponse bankPostPaymentResponse = restTemplate.postForObject(paymentSimulator,
          bankPostPaymentRequest, BankPostPaymentResponse.class);

      if (bankPostPaymentResponse == null) {
        throw new BankServiceUnavailableException("Bank simulator returned empty response", null);
      }

      return bankPostPaymentResponse;

    } catch (HttpServerErrorException.ServiceUnavailable exception) {
      throw new BankServiceUnavailableException("Bank simulator unavailable", exception);
    } catch (RestClientException exception) {
      throw new BankServiceUnavailableException("Failed to call bank simulator", exception);
    }
  }
}
