package com.college.canteen.service;

import com.college.canteen.entity.SmsLog;
import com.college.canteen.repository.SmsLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

// Dummy SMS: no real message is sent. The message is saved in the sms_logs table
// (the admin can see it on the "SMS log" page) and printed in the console.
@Service
public class DummySmsService implements SmsService {

    private final SmsLogRepository smsLogRepository;

    public DummySmsService(SmsLogRepository smsLogRepository) {
        this.smsLogRepository = smsLogRepository;
    }

    @Override
    public void sendSms(String phoneNumber, String message, Long orderId) {
        SmsLog log = new SmsLog();
        log.setPhoneNumber(phoneNumber);
        log.setMessage(message);
        log.setOrderId(orderId);
        log.setSentAt(LocalDateTime.now());
        smsLogRepository.save(log);

        System.out.println("[DUMMY SMS] To " + phoneNumber + " : " + message);
    }
}
