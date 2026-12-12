package com.college.canteen.repository;

import com.college.canteen.entity.SmsLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SmsLogRepository extends JpaRepository<SmsLog, Long> {

    // Newest message first (admin sees all messages)
    List<SmsLog> findAllByOrderBySentAtDesc();

    // Messages sent to one phone number (a customer sees only his or her own)
    List<SmsLog> findByPhoneNumberOrderBySentAtDesc(String phoneNumber);
}
