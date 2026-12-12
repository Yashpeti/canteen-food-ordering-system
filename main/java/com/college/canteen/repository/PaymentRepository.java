package com.college.canteen.repository;

import com.college.canteen.entity.Payment;
import com.college.canteen.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Dashboard: money received in total (null when there is no payment)
    @Query("select sum(p.amount) from Payment p where p.status = :status")
    BigDecimal sumByStatus(@Param("status") PaymentStatus status);

    // Dashboard: money received between two date-times
    @Query("select sum(p.amount) from Payment p where p.status = :status and p.paidAt between :start and :end")
    BigDecimal sumByStatusBetween(@Param("status") PaymentStatus status,
                                  @Param("start") LocalDateTime start,
                                  @Param("end") LocalDateTime end);
}
