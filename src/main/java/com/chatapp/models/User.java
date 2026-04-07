package com.chatapp.models;

public class User {
    private String userId;
    private String username;
    private boolean online;

    public User(String userId, String username) {
        this.userId = userId;
        this.username = username;
        this.online = true;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    @Override
    public String toString() {
        return "User{" +
                "userId='" + userId + '\'' +
                ", username='" + username + '\'' +
                ", online=" + online +
                '}';
    }
}
