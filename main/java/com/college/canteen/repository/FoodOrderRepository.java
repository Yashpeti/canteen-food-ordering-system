package com.college.canteen.repository;

import com.college.canteen.entity.FoodOrder;
import com.college.canteen.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface FoodOrderRepository extends JpaRepository<FoodOrder, Long> {

    // Orders of one customer: SELECT * FROM food_orders WHERE customer_id = ?
    List<FoodOrder> findByCustomerId(Long customerId);

    // Dashboard: number of orders with a given status
    long countByStatus(OrderStatus status);

    // Dashboard: number of orders placed between two date-times
    long countByOrderDateTimeBetween(LocalDateTime start, LocalDateTime end);
}
