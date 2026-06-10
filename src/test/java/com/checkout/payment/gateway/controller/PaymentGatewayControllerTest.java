package com.checkout.payment.gateway.controller;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.client.BankClientSimulator;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.BankServiceUnavailableException;
import com.checkout.payment.gateway.model.BankPostPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerTest {

  @Autowired
  private MockMvc mvc;
  @Autowired
  PaymentsRepository paymentsRepository;

  @MockBean
  private BankClientSimulator bankClientSimulator;

  @Test
  void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(UUID.randomUUID());
    payment.setAmount(10);
    payment.setCurrency("USD");
    payment.setStatus(PaymentStatus.AUTHORIZED);
    payment.setExpiryMonth(12);
    payment.setExpiryYear(2024);
    payment.setCardNumberLastFour(4321);

    paymentsRepository.add(payment);

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + payment.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.status").value(payment.getStatus().getName()))
        .andExpect(jsonPath("$.card_number_last_four").value(payment.getCardNumberLastFour()))
        .andExpect(jsonPath("$.expiry_month").value(payment.getExpiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(payment.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(payment.getCurrency()))
        .andExpect(jsonPath("$.amount").value(payment.getAmount()));
  }

  @Test
  void whenPaymentWithIdDoesNotExistThen404IsReturned() throws Exception {
    UUID id = UUID.randomUUID();
    mvc.perform(MockMvcRequestBuilders.get("/payment/" + id))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("Payment with ID " + id + " not found"));
  }

  @Test
  void whenPaymentRequestIsInvalidThenPaymentIsRejectedAndBankNotCalled() throws Exception {

    String requestBody = """
        {
          "amount": 28,
          "currency":"RTS",
          "cvv": "345",
          "card_number":"12654578321673",
          "expiry_month": 7,
          "expiry_year": 2026
        }
        """;


    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()));

    verifyNoInteractions(bankClientSimulator);
  }

  @Test
  void whenBankAuthorisePaymentThenAuthorisedPaymentResponseReturned() throws Exception {
    BankPostPaymentResponse response = new BankPostPaymentResponse();
    response.setAuthorized(true);
    response.setAuthorizationCode(UUID.randomUUID().toString());

    when(bankClientSimulator.processPayment(any())).thenReturn(response);

    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(UUID.randomUUID());
    payment.setAmount(28);
    payment.setCurrency("GBP");
    payment.setStatus(PaymentStatus.AUTHORIZED);
    payment.setExpiryMonth(7);
    payment.setExpiryYear(2026);
    payment.setCardNumberLastFour(1673);

    String requestBody = """
        {
          "amount": 28,
          "currency":"GBP",
          "cvv": "345",
          "card_number":"12654578321673",
          "expiry_month": 7,
          "expiry_year": 2026
        }
        """;

    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.status").value(payment.getStatus().getName()))
        .andExpect(jsonPath("$.card_number_last_four").value(payment.getCardNumberLastFour()))
        .andExpect(jsonPath("$.expiry_month").value(payment.getExpiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(payment.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(payment.getCurrency()))
        .andExpect(jsonPath("$.amount").value(payment.getAmount()));
  }

  @Test
  void whenBankDeclinesPaymentThenDeclinesPaymentResponseReturned() throws Exception {
    BankPostPaymentResponse response = new BankPostPaymentResponse();
    response.setAuthorized(false);
    response.setAuthorizationCode(UUID.randomUUID().toString());

    when(bankClientSimulator.processPayment(any())).thenReturn(response);

    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(UUID.randomUUID());
    payment.setAmount(28);
    payment.setCurrency("GBP");
    payment.setStatus(PaymentStatus.DECLINED);
    payment.setExpiryMonth(7);
    payment.setExpiryYear(2026);
    payment.setCardNumberLastFour(1672);

    String requestBody = """
        {
          "amount": 28,
          "currency":"GBP",
          "cvv": "345",
          "card_number":"12654578321672",
          "expiry_month": 7,
          "expiry_year": 2026
        }
        """;

    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.status").value(payment.getStatus().getName()))
        .andExpect(jsonPath("$.card_number_last_four").value(payment.getCardNumberLastFour()))
        .andExpect(jsonPath("$.expiry_month").value(payment.getExpiryMonth()))
        .andExpect(jsonPath("$.expiry_year").value(payment.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(payment.getCurrency()))
        .andExpect(jsonPath("$.amount").value(payment.getAmount()));
  }

  @Test
  void whenBankSimulatorIsUnavailableThen503IsReturned() throws Exception {

    when(bankClientSimulator.processPayment(any())).thenThrow(new BankServiceUnavailableException(
        "Bank simulator unavailable", new RuntimeException("simulator unavailable")));

    String requestBody = """
        {
          "amount": 28,
          "currency":"GBP",
          "cvv": "345",
          "card_number":"12654578321670",
          "expiry_month": 7,
          "expiry_year": 2026
        }
        """;


    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.message").value("Bank simulator unavailable"));
  }

  @Test
  void whenPaymentRequestIsInvalidWithCardNumberThenPaymentIsRejectedAndBankNotCalled() throws Exception {

    String requestBody = """
        {
          "amount": 28,
          "currency":"GBP",
          "cvv": "345",
          "card_number":"126",
          "expiry_month": 7,
          "expiry_year": 2026
        }
        """;


    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()));

    verifyNoInteractions(bankClientSimulator);
  }

  @Test
  void whenPaymentRequestIsInvalidWithAmountThenPaymentIsRejectedAndBankNotCalled() throws Exception {

    String requestBody = """
        {
          "amount": 0,
          "currency":"GBP",
          "cvv": "345",
          "card_number":"12654578321671",
          "expiry_month": 7,
          "expiry_year": 2026
        }
        """;


    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()));

    verifyNoInteractions(bankClientSimulator);
  }

  @Test
  void whenPaymentRequestIsInvalidWithCvvThenPaymentIsRejectedAndBankNotCalled() throws Exception {

    String requestBody = """
        {
          "amount": 110,
          "currency":"GBP",
          "cvv": "35",
          "card_number":"12654578321671",
          "expiry_month": 7,
          "expiry_year": 2026
        }
        """;


    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()));

    verifyNoInteractions(bankClientSimulator);
  }

  @Test
  void whenPaymentRequestIsInvalidWithExpiryThenPaymentIsRejectedAndBankNotCalled() throws Exception {

    String requestBody = """
        {
          "amount": 110,
          "currency":"GBP",
          "cvv": "351",
          "card_number":"12654578321671",
          "expiry_month": 7,
          "expiry_year": 2024
        }
        """;


    mvc.perform(post("/payment")
            .contentType(MediaType.APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value(PaymentStatus.REJECTED.getName()));

    verifyNoInteractions(bankClientSimulator);
  }
}
