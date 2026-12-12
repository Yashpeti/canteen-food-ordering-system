package com.college.canteen.service;

// Any SMS provider (dummy, Twilio, Fast2SMS ...) only has to implement this one method.
public interface SmsService {

    void sendSms(String phoneNumber, String message, Long orderId);
}
