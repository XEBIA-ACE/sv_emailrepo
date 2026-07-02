package com.usermanagement.emailverification.model;

public class LoginResponse {

    private boolean authenticated;
    private String message;
    private String email;
    private String accessToken;

    public LoginResponse() {
    }

    public LoginResponse(boolean authenticated, String message, String email, String accessToken) {
        this.authenticated = authenticated;
        this.message = message;
        this.email = email;
        this.accessToken = accessToken;
    }

    public boolean isAuthenticated() {
        return authenticated;
    }

    public void setAuthenticated(boolean authenticated) {
        this.authenticated = authenticated;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }
}
