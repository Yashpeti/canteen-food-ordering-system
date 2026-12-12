package com.college.canteen.dto;

import java.math.BigDecimal;

public class OrderItemResponse {

    private Long foodId;
    private String foodName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;

    public OrderItemResponse(Long foodId, String foodName, Integer quantity, BigDecimal unitPrice, BigDecimal subtotal) {
        this.foodId = foodId;
        this.foodName = foodName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    public Long getFoodId() { return foodId; }
    public String getFoodName() { return foodName; }
    public Integer getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getSubtotal() { return subtotal; }
}
