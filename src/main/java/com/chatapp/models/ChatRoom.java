package com.chatapp.models;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import com.chatapp.server.ChatClientConnection;

public class ChatRoom {
    private String roomId;
    private String roomName;
    private Map<String, ChatClientConnection> users;
    private List<Message> messageHistory;
    private long createdAt;

    public ChatRoom(String roomId, String roomName) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.users = new ConcurrentHashMap<>();
        this.messageHistory = Collections.synchronizedList(new ArrayList<>());
        this.createdAt = System.currentTimeMillis();
    }

    public void addUser(String userId, ChatClientConnection handler) {
        users.put(userId, handler);
    }

    public void removeUser(String userId) {
        users.remove(userId);
    }

    public ChatClientConnection getUser(String userId) {
        return users.get(userId);
    }

    public Collection<ChatClientConnection> getAllUsers() {
        return new ArrayList<>(users.values());
    }

    public void addMessage(Message message) {
        messageHistory.add(message);
    }

    public int removeMessagesBySender(String senderId) {
        synchronized (messageHistory) {
            int before = messageHistory.size();
            messageHistory.removeIf(msg -> senderId.equals(msg.getSenderId()));
            return before - messageHistory.size();
        }
    }

    public List<Message> getMessageHistory() {
        return new ArrayList<>(messageHistory);
    }

    public int getUserCount() {
        return users.size();
    }

    public String getRoomId() {
        return roomId;
    }

    public String getRoomName() {
        return roomName;
    }

    public Set<String> getUserIds() {
        return new HashSet<>(users.keySet());
    }

    @Override
    public String toString() {
        return "ChatRoom{" +
                "roomId='" + roomId + '\'' +
                ", roomName='" + roomName + '\'' +
                ", userCount=" + users.size() +
                '}';
    }
}
