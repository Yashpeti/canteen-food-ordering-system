package com.college.canteen.dto;

import java.time.LocalDateTime;

public class SmsLogResponse {

    private Long id;
    private String phoneNumber;
    private String message;
    private Long orderId;
    private LocalDateTime sentAt;

    public SmsLogResponse(Long id, String phoneNumber, String message, Long orderId, LocalDateTime sentAt) {
        this.id = id;
        this.phoneNumber = phoneNumber;
        this.message = message;
        this.orderId = orderId;
        this.sentAt = sentAt;
    }

    public Long getId() { return id; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getMessage() { return message; }
    public Long getOrderId() { return orderId; }
    public LocalDateTime getSentAt() { return sentAt; }
}
