package com.college.canteen.dto;

import com.college.canteen.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class PaymentRequest {

    @NotNull(message = "Choose a payment method")
    private PaymentMethod method;

    @Size(max = 100, message = "UPI id is too long")
    private String upiId;

    @Size(max = 30, message = "Card number is too long")
    private String cardNumber;

    public PaymentRequest() {
    }

    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }

    public String getUpiId() { return upiId; }
    public void setUpiId(String upiId) { this.upiId = upiId; }

    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }
}
