package com.example.bloodlink.core.models;

public class LoginResponse {
    public String access_token, refresh_token;
    public User user;
    public static class User { public String id, email; }
}
