package com.staysmart.stay_smart.dto;

public class AdminLoginResponse {
    private boolean success;
    private String message;
    private String redirectTo;
    private String authToken;

    public AdminLoginResponse(boolean success, String message, String redirectTo, String authToken) {
        this.success = success;
        this.message = message;
        this.redirectTo = redirectTo;
        this.authToken = authToken;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRedirectTo() {
        return redirectTo;
    }

    public void setRedirectTo(String redirectTo) {
        this.redirectTo = redirectTo;
    }

    public String getAuthToken() {
        return authToken;
    }

    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }
}
