package com.college.canteen.service;

import com.college.canteen.dto.DashboardResponse;
import com.college.canteen.dto.TopFoodResponse;
import com.college.canteen.entity.OrderStatus;
import com.college.canteen.entity.PaymentStatus;
import com.college.canteen.repository.FoodOrderRepository;
import com.college.canteen.repository.OrderItemRepository;
import com.college.canteen.repository.PaymentRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    private final FoodOrderRepository foodOrderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;

    public DashboardService(FoodOrderRepository foodOrderRepository,
                            OrderItemRepository orderItemRepository,
                            PaymentRepository paymentRepository) {
        this.foodOrderRepository = foodOrderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
    }

    // Numbers shown on the admin dashboard. Sales = payments with status PAID.
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        LocalDateTime endOfToday = LocalDate.now().atTime(LocalTime.MAX);

        long totalOrders = foodOrderRepository.count();
        long todayOrders = foodOrderRepository.countByOrderDateTimeBetween(startOfToday, endOfToday);
        long pendingOrders = foodOrderRepository.countByStatus(OrderStatus.PENDING);

        BigDecimal totalSales = zeroIfNull(paymentRepository.sumByStatus(PaymentStatus.PAID));
        BigDecimal todaySales = zeroIfNull(
                paymentRepository.sumByStatusBetween(PaymentStatus.PAID, startOfToday, endOfToday));

        // Top 5 most ordered foods
        List<TopFoodResponse> topFoods = new ArrayList<>();
        List<Object[]> rows = orderItemRepository.findTopFoods(OrderStatus.CANCELLED, PageRequest.of(0, 5));
        for (Object[] row : rows) {
            topFoods.add(new TopFoodResponse((String) row[0], ((Number) row[1]).longValue()));
        }

        return new DashboardResponse(totalOrders, todayOrders, pendingOrders, totalSales, todaySales, topFoods);
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
