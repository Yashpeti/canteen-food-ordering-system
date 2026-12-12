package com.college.canteen.dto;

import java.math.BigDecimal;

public class FoodResponse {

    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private Boolean available;
    private boolean hasImage;     // true when the admin uploaded a photo (otherwise a default picture is shown)

    public FoodResponse(Long id, String name, String description, BigDecimal price,
                        Boolean available, boolean hasImage) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.available = available;
        this.hasImage = hasImage;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public Boolean getAvailable() { return available; }
    public boolean isHasImage() { return hasImage; }
}
