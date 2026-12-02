package com.staysmart.stay_smart.dto;

import com.staysmart.stay_smart.entity.UserEntity;

public class UserProfileResponse {
    private Long userSkSeq;
    private String userName;
    private String userEmail;
    private String phone;
    private String address;
    private String userId;
    private String status;
    private String createDate;

    public static UserProfileResponse from(UserEntity user) {
        UserProfileResponse response = new UserProfileResponse();
        response.setUserSkSeq(user.getUserSkSeq());
        response.setUserName(user.getUserName());
        response.setUserEmail(user.getUserEmail());
        response.setPhone(user.getPhone());
        response.setAddress(user.getAddress());
        response.setUserId(user.getUserId());
        response.setStatus(user.getStatus());
        response.setCreateDate(user.getCreateDate());
        return response;
    }

    public Long getUserSkSeq() {
        return userSkSeq;
    }

    public void setUserSkSeq(Long userSkSeq) {
        this.userSkSeq = userSkSeq;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreateDate() {
        return createDate;
    }

    public void setCreateDate(String createDate) {
        this.createDate = createDate;
    }
}
