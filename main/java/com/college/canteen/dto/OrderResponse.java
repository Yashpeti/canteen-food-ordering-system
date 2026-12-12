package com.college.canteen.dto;

import com.college.canteen.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderResponse {

    private Long id;
    private Long customerId;
    private String customerName;
    private LocalDateTime orderDateTime;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private String paymentStatus;     // PENDING, PAID, FAILED, REFUNDED (null for very old orders)
    private String paymentMethod;     // UPI, CARD, CASH (null until chosen)
    private String transactionId;
    private List<OrderItemResponse> items;

    public OrderResponse(Long id, Long customerId, String customerName, LocalDateTime orderDateTime,
                         OrderStatus status, BigDecimal totalAmount, String paymentStatus,
                         String paymentMethod, String transactionId, List<OrderItemResponse> items) {
        this.id = id;
        this.customerId = customerId;
        this.customerName = customerName;
        this.orderDateTime = orderDateTime;
        this.status = status;
        this.totalAmount = totalAmount;
        this.paymentStatus = paymentStatus;
        this.paymentMethod = paymentMethod;
        this.transactionId = transactionId;
        this.items = items;
    }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public LocalDateTime getOrderDateTime() { return orderDateTime; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getTransactionId() { return transactionId; }
    public List<OrderItemResponse> getItems() { return items; }
}
