package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.client.BankClientSimulator;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.BankPostPaymentRequest;
import com.checkout.payment.gateway.model.BankPostPaymentResponse;
import com.checkout.payment.gateway.model.GetPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import com.checkout.payment.gateway.util.PaymentProcessUtil;
import com.checkout.payment.gateway.validator.PostPaymentRequestValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentGatewayService {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentGatewayService.class);

  private final PaymentsRepository paymentsRepository;

  private final PostPaymentRequestValidator postPaymentRequestValidator;

  private final BankClientSimulator bankClientSimulator;

  public PaymentGatewayService(PaymentsRepository paymentsRepository,
      PostPaymentRequestValidator postPaymentRequestValidator,
      BankClientSimulator bankClientSimulator) {
    this.paymentsRepository = paymentsRepository;
    this.postPaymentRequestValidator = postPaymentRequestValidator;
    this.bankClientSimulator = bankClientSimulator;
  }

  public GetPaymentResponse getPaymentById(UUID id) {
    LOG.debug("Requesting access to payment with ID {}", id);
    PostPaymentResponse postPaymentResponse = paymentsRepository.get(id)
        .orElseThrow(() -> new EventProcessingException("Payment with ID " + id + " not found"));

    return getGetPaymentResponse(postPaymentResponse);
  }

  public PostPaymentResponse processPayment(PostPaymentRequest paymentRequest) {
    LOG.debug("Requesting payment to bank with {}", paymentRequest);

    if (!postPaymentRequestValidator.validatePostPaymentRequest(paymentRequest)) {
      LOG.warn("Payment request rejected due to invalid payment details");
      PostPaymentResponse response = new PostPaymentResponse();
      response.setStatus(PaymentStatus.REJECTED);
      return response;
    }

    YearMonth expiry = YearMonth.of(paymentRequest.getExpiryYear(),
        paymentRequest.getExpiryMonth());
    String expiryDate = expiry.format(DateTimeFormatter.ofPattern("MM/yyyy"));

    BankPostPaymentRequest request = getBankPostPaymentRequest(paymentRequest, expiryDate);

    BankPostPaymentResponse bankPostPaymentResponse = bankClientSimulator.processPayment(request);
    return saveResponse(paymentRequest, bankPostPaymentResponse.isAuthorized());
  }

  private GetPaymentResponse getGetPaymentResponse(PostPaymentResponse postPaymentResponse) {
    GetPaymentResponse response = new GetPaymentResponse();
    response.setId(postPaymentResponse.getId());
    response.setCardNumberLastFour(postPaymentResponse.getCardNumberLastFour());
    response.setCurrency(postPaymentResponse.getCurrency());
    response.setAmount(postPaymentResponse.getAmount());
    response.setExpiryMonth(postPaymentResponse.getExpiryMonth());
    response.setExpiryYear(postPaymentResponse.getExpiryYear());
    response.setStatus(postPaymentResponse.getStatus());
    return response;
  }

  private BankPostPaymentRequest getBankPostPaymentRequest(PostPaymentRequest paymentRequest,
      String expiryDate) {
    BankPostPaymentRequest request = new BankPostPaymentRequest();
    request.setCardNumber(paymentRequest.getCardNumber());
    request.setExpiryDate(expiryDate);
    request.setCurrency(paymentRequest.getCurrency());
    request.setAmount(paymentRequest.getAmount());
    request.setCvv(paymentRequest.getCvv());
    return request;
  }

  private PostPaymentResponse saveResponse(PostPaymentRequest request,
      boolean isAuthorized) {
    PostPaymentResponse response = new PostPaymentResponse();
    response.setId(UUID.randomUUID());
    response.setStatus(isAuthorized ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED);
    response.setExpiryMonth(request.getExpiryMonth());
    response.setExpiryYear(request.getExpiryYear());
    response.setAmount(request.getAmount());
    response.setCurrency(request.getCurrency().trim().toUpperCase());
    response.setCardNumberLastFour(
        PaymentProcessUtil.getCardNumberLastFour(request.getCardNumber()));
    paymentsRepository.add(response);
    LOG.info("Payment processed successfully with ID: {} and Status: {}", response.getId(),
        response.getStatus());
    return response;
  }
}
