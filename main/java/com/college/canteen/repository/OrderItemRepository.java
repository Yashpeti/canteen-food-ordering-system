package com.college.canteen.repository;

import com.college.canteen.entity.OrderItem;
import com.college.canteen.entity.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // Most ordered foods (food name, total quantity), highest first, cancelled orders ignored
    @Query("select f.name, sum(i.quantity) from OrderItem i join i.food f join i.order o "
            + "where o.status <> :cancelled group by f.name order by sum(i.quantity) desc")
    List<Object[]> findTopFoods(@Param("cancelled") OrderStatus cancelled, Pageable pageable);
}
