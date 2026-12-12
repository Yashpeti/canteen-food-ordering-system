package com.college.canteen.service;

import com.college.canteen.dto.SmsLogResponse;
import com.college.canteen.entity.AppUser;
import com.college.canteen.entity.SmsLog;
import com.college.canteen.exception.ResourceNotFoundException;
import com.college.canteen.repository.AppUserRepository;
import com.college.canteen.repository.SmsLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

// Shows the dummy SMS messages: the admin sees all of them, a customer sees only his or her own
@Service
public class MessageService {

    private final SmsLogRepository smsLogRepository;
    private final AppUserRepository appUserRepository;

    public MessageService(SmsLogRepository smsLogRepository, AppUserRepository appUserRepository) {
        this.smsLogRepository = smsLogRepository;
        this.appUserRepository = appUserRepository;
    }

    @Transactional(readOnly = true)
    public List<SmsLogResponse> getAllMessages() {
        return toResponses(smsLogRepository.findAllByOrderBySentAtDesc());
    }

    @Transactional(readOnly = true)
    public List<SmsLogResponse> getMyMessages(String email) {
        AppUser appUser = appUserRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));

        if (appUser.getCustomer() == null) {
            return new ArrayList<>();
        }
        String phoneNumber = "+91" + appUser.getCustomer().getPhone();
        return toResponses(smsLogRepository.findByPhoneNumberOrderBySentAtDesc(phoneNumber));
    }

    private List<SmsLogResponse> toResponses(List<SmsLog> logs) {
        List<SmsLogResponse> responses = new ArrayList<>();
        for (SmsLog log : logs) {
            responses.add(new SmsLogResponse(log.getId(), log.getPhoneNumber(), log.getMessage(),
                    log.getOrderId(), log.getSentAt()));
        }
        return responses;
    }
}
