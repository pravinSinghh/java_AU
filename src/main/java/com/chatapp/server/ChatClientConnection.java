package com.chatapp.server;

public interface ChatClientConnection {
    void sendMessage(String message);
    String getUserId();
    String getUsername();
}