package com.staysmart.stay_smart.dto;

public class UserLoginResponse {
    private boolean success;
    private String message;
    private UserProfileResponse user;
    private String authToken;

    public UserLoginResponse(boolean success, String message, UserProfileResponse user, String authToken) {
        this.success = success;
        this.message = message;
        this.user = user;
        this.authToken = authToken;
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public UserProfileResponse getUser() { return user; }
    public void setUser(UserProfileResponse user) { this.user = user; }

    public String getAuthToken() { return authToken; }
    public void setAuthToken(String authToken) { this.authToken = authToken; }
}
