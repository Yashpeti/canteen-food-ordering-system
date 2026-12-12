package com.college.canteen.dto;

import java.math.BigDecimal;
import java.util.List;

public class DashboardResponse {

    private long totalOrders;
    private long todayOrders;
    private long pendingOrders;
    private BigDecimal totalSales;
    private BigDecimal todaySales;
    private List<TopFoodResponse> topFoods;

    public DashboardResponse(long totalOrders, long todayOrders, long pendingOrders,
                             BigDecimal totalSales, BigDecimal todaySales,
                             List<TopFoodResponse> topFoods) {
        this.totalOrders = totalOrders;
        this.todayOrders = todayOrders;
        this.pendingOrders = pendingOrders;
        this.totalSales = totalSales;
        this.todaySales = todaySales;
        this.topFoods = topFoods;
    }

    public long getTotalOrders() { return totalOrders; }
    public long getTodayOrders() { return todayOrders; }
    public long getPendingOrders() { return pendingOrders; }
    public BigDecimal getTotalSales() { return totalSales; }
    public BigDecimal getTodaySales() { return todaySales; }
    public List<TopFoodResponse> getTopFoods() { return topFoods; }
}
