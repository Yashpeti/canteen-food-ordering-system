package com.college.canteen.service;

import com.college.canteen.dto.PaymentRequest;
import com.college.canteen.entity.FoodOrder;
import com.college.canteen.entity.OrderStatus;
import com.college.canteen.entity.Payment;
import com.college.canteen.entity.PaymentMethod;
import com.college.canteen.entity.PaymentStatus;
import com.college.canteen.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Plain unit tests: PaymentService needs no database and no mocks.
class PaymentServiceTest {

    private PaymentService paymentService;
    private FoodOrder order;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService();

        order = new FoodOrder();
        order.setId(1L);
        order.setStatus(OrderStatus.PENDING);
        order.setTotalAmount(new BigDecimal("140.00"));
        paymentService.createPendingPayment(order);
    }

    private PaymentRequest card(String number) {
        PaymentRequest request = new PaymentRequest();
        request.setMethod(PaymentMethod.CARD);
        request.setCardNumber(number);
        return request;
    }

    private PaymentRequest upi(String upiId) {
        PaymentRequest request = new PaymentRequest();
        request.setMethod(PaymentMethod.UPI);
        request.setUpiId(upiId);
        return request;
    }

    @Test
    void newOrderHasPendingPaymentWithOrderAmount() {
        assertEquals(PaymentStatus.PENDING, order.getPayment().getStatus());
        assertEquals(0, new BigDecimal("140.00").compareTo(order.getPayment().getAmount()));
    }

    @Test
    void validCardIsApproved() {
        paymentService.processPayment(order, card("4242 4242 4242 4242"));

        Payment payment = order.getPayment();
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(PaymentMethod.CARD, payment.getMethod());
        assertNotNull(payment.getTransactionId());
        assertEquals("Card ending 4242", payment.getDetail());   // only the last 4 digits are stored
    }

    @Test
    void cardEndingWithZerosIsDeclined() {
        paymentService.processPayment(order, card("4242424242420000"));

        assertEquals(PaymentStatus.FAILED, order.getPayment().getStatus());
        assertNull(order.getPayment().getTransactionId());
    }

    @Test
    void cardWithWrongLengthIsRejected() {
        assertThrows(BadRequestException.class, () -> paymentService.processPayment(order, card("1234")));
    }

    @Test
    void validUpiIsApproved() {
        paymentService.processPayment(order, upi("rahul@upi"));

        assertEquals(PaymentStatus.PAID, order.getPayment().getStatus());
    }

    @Test
    void upiStartingWithFailIsDeclined() {
        paymentService.processPayment(order, upi("fail@upi"));

        assertEquals(PaymentStatus.FAILED, order.getPayment().getStatus());
    }

    @Test
    void invalidUpiIdIsRejected() {
        assertThrows(BadRequestException.class, () -> paymentService.processPayment(order, upi("rahul")));
    }

    @Test
    void cashStaysPendingUntilAdminMarksItReceived() {
        PaymentRequest request = new PaymentRequest();
        request.setMethod(PaymentMethod.CASH);

        paymentService.processPayment(order, request);
        assertEquals(PaymentStatus.PENDING, order.getPayment().getStatus());
        assertEquals(PaymentMethod.CASH, order.getPayment().getMethod());

        paymentService.markCashReceived(order);
        assertEquals(PaymentStatus.PAID, order.getPayment().getStatus());
    }

    @Test
    void paidOrderCannotBePaidAgain() {
        paymentService.processPayment(order, upi("rahul@upi"));

        assertThrows(BadRequestException.class, () -> paymentService.processPayment(order, upi("rahul@upi")));
    }

    @Test
    void failedPaymentCanBeRetried() {
        paymentService.processPayment(order, upi("fail@upi"));
        paymentService.processPayment(order, upi("rahul@upi"));

        assertEquals(PaymentStatus.PAID, order.getPayment().getStatus());
    }

    @Test
    void paidOrderIsRefundedOnCancel() {
        paymentService.processPayment(order, upi("rahul@upi"));

        paymentService.refundIfPaid(order);

        assertEquals(PaymentStatus.REFUNDED, order.getPayment().getStatus());
    }

    @Test
    void orderCannotBeCompletedBeforePayment() {
        assertThrows(BadRequestException.class, () -> paymentService.requirePaidBeforeCompletion(order));

        paymentService.processPayment(order, upi("rahul@upi"));
        paymentService.requirePaidBeforeCompletion(order);   // no exception now
    }
}
