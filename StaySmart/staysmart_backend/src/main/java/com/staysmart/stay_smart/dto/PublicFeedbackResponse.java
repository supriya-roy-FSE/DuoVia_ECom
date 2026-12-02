package com.staysmart.stay_smart.dto;

import com.staysmart.stay_smart.entity.FeedbackEntity;

import java.time.LocalDateTime;

public class PublicFeedbackResponse {
    private Long id;
    private String customerName;
    private String message;
    private Integer rating;
    private String photoUrl;
    private LocalDateTime createdAt;

    public static PublicFeedbackResponse from(FeedbackEntity feedback) {
        PublicFeedbackResponse response = new PublicFeedbackResponse();
        response.setId(feedback.getId());
        response.setCustomerName(feedback.getCustomerName());
        response.setMessage(feedback.getMessage());
        response.setRating(feedback.getRating());
        response.setPhotoUrl(feedback.getPhotoUrl());
        response.setCreatedAt(feedback.getCreatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
