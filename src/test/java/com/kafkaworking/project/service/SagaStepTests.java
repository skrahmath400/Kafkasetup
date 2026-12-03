package com.kafkaworking.project.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.OrderEvent;
import com.kafkaworking.project.dto.PaymentWebhook;
import com.kafkaworking.project.entity.PaymentStatus;
import com.kafkaworking.project.entity.PaymentTransaction;
import com.kafkaworking.project.entity.StockReservation;
import com.kafkaworking.project.gateway.PaymentGateway;
import com.kafkaworking.project.outbox.Outbox;
import com.kafkaworking.project.repository.OrderRepository;
import com.kafkaworking.project.repository.PaymentRepository;
import com.kafkaworking.project.repository.ProductRepository;
import com.kafkaworking.project.repository.StockReservationRepository;

class SagaStepTests {

    private final Outbox outbox = mock(Outbox.class);
    private final TransactionTemplate transaction = mock(TransactionTemplate.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PaymentGateway gateway = mock(PaymentGateway.class);
    private final PaymentService paymentService = new PaymentService(payments, mock(OrderRepository.class), gateway,
            outbox, transaction, new ThroughputMonitor());

    @Test
    void redeliveredPlacedEventDoesNotDeductStockAgain() {
        ProductRepository products = mock(ProductRepository.class);
        StockReservationRepository reservations = mock(StockReservationRepository.class);
        doAnswer(call -> {
            call.<Consumer<TransactionStatus>>getArgument(0).accept(null);
            return null;
        }).when(transaction).executeWithoutResult(any());
        when(reservations.existsById(1L)).thenReturn(true);
        InventoryService inventory = new InventoryService(products, reservations, transaction, outbox,
                new ThroughputMonitor());
        inventory.reserveStock(event());

        verify(products, never()).deductStock(anyLong(), anyInt());
        verifyNoInteractions(outbox);
    }

    @Test
    void redeliveredReservedEventDoesNotCreateSecondPayment() {
        when(payments.findByOrderId(1L)).thenReturn(List.of(payment(PaymentStatus.SUCCESS)));

        paymentService.requestPayment(event());

        verifyNoInteractions(gateway, outbox);
    }

    @Test
    void webhookWithWrongAmountChangesNothing() {
        when(payments.findByTransactionId("p1")).thenReturn(Optional.of(payment(PaymentStatus.CREATED)));

        assertThrows(ResponseStatusException.class,
                () -> paymentService.handleWebhook(new PaymentWebhook("p1", "SUCCESS", BigDecimal.ONE)));

        verify(payments, never()).changeStatus(any(), any(), any());
    }

    @Test
    void moneyArrivingAfterExpiryIsRefunded() {
        when(payments.findByTransactionId("p1")).thenReturn(Optional.of(payment(PaymentStatus.EXPIRED)));

        paymentService.handleWebhook(new PaymentWebhook("p1", "SUCCESS", BigDecimal.TEN));

        verify(gateway).refund("p1", BigDecimal.TEN);
        verifyNoInteractions(outbox);
    }

    private PaymentTransaction payment(PaymentStatus status) {
        PaymentTransaction payment = new PaymentTransaction();
        payment.setId(1L);
        payment.setOrderId(1L);
        payment.setTransactionId("p1");
        payment.setAmount(BigDecimal.TEN);
        payment.setPaymentStatus(status);
        return payment;
    }

    private OrderEvent event() {
        OrderEvent event = new OrderEvent();
        event.setOrderId(1L);
        return event;
    }
}
