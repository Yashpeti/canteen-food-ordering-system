package com.college.canteen.dto;

public class TopFoodResponse {

    private String name;
    private long quantitySold;

    public TopFoodResponse(String name, long quantitySold) {
        this.name = name;
        this.quantitySold = quantitySold;
    }

    public String getName() { return name; }
    public long getQuantitySold() { return quantitySold; }
}
