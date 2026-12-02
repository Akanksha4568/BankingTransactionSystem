package com.banking.dto.response;

public class LoginResponse {

    private Long userId;
    private String username;
    private String role;
    private String token;
    private boolean mustChangePassword;

    public LoginResponse() {}

    public LoginResponse(
            Long userId,
            String username,
            String role,
            String token,
            boolean mustChangePassword) {

        this.userId = userId;
        this.username = username;
        this.role = role;
        this.token = token;
        this.mustChangePassword = mustChangePassword;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public String getToken() {
        return token;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }
}