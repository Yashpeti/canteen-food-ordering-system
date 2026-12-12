package com.college.canteen.dto;

public class FoodImageResponse {

    private String contentType;
    private byte[] data;

    public FoodImageResponse(String contentType, byte[] data) {
        this.contentType = contentType;
        this.data = data;
    }

    public String getContentType() { return contentType; }
    public byte[] getData() { return data; }
}
