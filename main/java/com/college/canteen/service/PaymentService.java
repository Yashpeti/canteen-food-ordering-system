package com.college.canteen.service;

import com.college.canteen.dto.PaymentRequest;
import com.college.canteen.entity.FoodOrder;
import com.college.canteen.entity.OrderStatus;
import com.college.canteen.entity.Payment;
import com.college.canteen.entity.PaymentMethod;
import com.college.canteen.entity.PaymentStatus;
import com.college.canteen.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

// Dummy payment gateway. No real money moves. Test rules:
//   CARD : a card number ending with 0000 is declined, every other 16-digit number is approved
//   UPI  : a UPI id starting with "fail" is declined, every other valid id is approved
//   CASH : stays PENDING until the admin marks the cash as received
@Service
public class PaymentService {

    // Called when an order is placed: the payment starts as PENDING
    public Payment createPendingPayment(FoodOrder order) {
        Payment payment = new Payment();
        payment.setAmount(order.getTotalAmount());
        payment.setStatus(PaymentStatus.PENDING);
        order.attachPayment(payment);
        return payment;
    }

    // The customer pays (or chooses to pay at the counter)
    public void processPayment(FoodOrder order, PaymentRequest request) {
        Payment payment = order.getPayment();
        if (payment == null) {
            throw new BadRequestException("This order has no payment record");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("A cancelled order cannot be paid");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("This order is already paid");
        }

        PaymentMethod method = request.getMethod();
        payment.setMethod(method);

        if (method == PaymentMethod.CASH) {
            payment.setStatus(PaymentStatus.PENDING);
            payment.setDetail("Pay cash at the counter");
            return;
        }

        boolean approved;
        if (method == PaymentMethod.UPI) {
            String upiId = request.getUpiId() == null ? "" : request.getUpiId().trim();
            if (!upiId.matches("[A-Za-z0-9._-]+@[A-Za-z0-9]+")) {
                throw new BadRequestException("Enter a valid UPI id, for example name@upi");
            }
            payment.setDetail("UPI: " + upiId);
            approved = !upiId.toLowerCase().startsWith("fail");
        } else {
            String digits = request.getCardNumber() == null ? "" : request.getCardNumber().replaceAll("[^0-9]", "");
            if (digits.length() != 16) {
                throw new BadRequestException("Card number must be 16 digits");
            }
            payment.setDetail("Card ending " + digits.substring(12));   // only the last 4 digits are kept
            approved = !digits.endsWith("0000");
        }

        if (approved) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setTransactionId(newTransactionId("TXN"));
            payment.setPaidAt(LocalDateTime.now());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setTransactionId(null);
        }
    }

    // The admin received the money at the counter
    public void markCashReceived(FoodOrder order) {
        Payment payment = order.getPayment();
        if (payment == null) {
            throw new BadRequestException("This order has no payment record");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("A cancelled order cannot be paid");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new BadRequestException("This order is already paid");
        }

        if (payment.getMethod() == null) {
            payment.setMethod(PaymentMethod.CASH);
        }
        payment.setStatus(PaymentStatus.PAID);
        payment.setTransactionId(newTransactionId("CASH"));
        payment.setDetail("Payment received at the counter");
        payment.setPaidAt(LocalDateTime.now());
    }

    // A paid order that is cancelled gets a (dummy) refund
    public void refundIfPaid(FoodOrder order) {
        Payment payment = order.getPayment();
        if (payment != null && payment.getStatus() == PaymentStatus.PAID) {
            payment.setStatus(PaymentStatus.REFUNDED);
        }
    }

    // An order cannot be COMPLETED (handed over) before it is paid.
    // Old orders without any payment record are allowed.
    public void requirePaidBeforeCompletion(FoodOrder order) {
        Payment payment = order.getPayment();
        if (payment != null && payment.getStatus() != PaymentStatus.PAID) {
            throw new BadRequestException(
                    "Payment is not received yet. Mark the payment as received before completing the order");
        }
    }

    private String newTransactionId(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }
}
