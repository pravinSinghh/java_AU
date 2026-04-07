package com.chatapp.server;

import com.chatapp.models.ChatRoom;
import com.chatapp.models.Message;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.java_websocket.WebSocket;

import java.util.UUID;

public class WebSocketClientHandler implements ChatClientConnection {
    private final WebSocket socket;
    private final String userId;
    private String username;
    private String currentRoomId;
    private final Gson gson = new Gson();

    public WebSocketClientHandler(WebSocket socket) {
        this.socket = socket;
        this.userId = UUID.randomUUID().toString();
    }

    public void handleMessage(String message) {
        try {
            JsonObject jsonMessage = gson.fromJson(message, JsonObject.class);
            String messageType = jsonMessage.get("type").getAsString();

            switch (messageType) {
                case "JOIN":
                    handleJoin(jsonMessage);
                    break;
                case "SEND_MESSAGE":
                    handleSendMessage(jsonMessage);
                    break;
                case "LEAVE":
                    handleLeave(jsonMessage);
                    break;
                case "GET_USERS":
                    handleGetUsers(jsonMessage);
                    break;
                case "GET_HISTORY":
                    handleGetHistory(jsonMessage);
                    break;
                default:
                    System.out.println("Unknown message type: " + messageType);
            }
        } catch (Exception e) {
            System.out.println("Error handling message: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleJoin(JsonObject jsonMessage) {
        this.username = jsonMessage.get("username").getAsString();
        this.currentRoomId = jsonMessage.get("roomId").getAsString();

        ChatRoom room = ChatServer.getChatRoomManager().getOrCreateRoom(currentRoomId, currentRoomId);
        room.addUser(userId, this);

        JsonObject response = new JsonObject();
        response.addProperty("type", "JOIN_SUCCESS");
        response.addProperty("userId", userId);
        response.addProperty("username", username);
        response.addProperty("roomId", currentRoomId);
        sendMessage(response.toString());

        broadcastToRoom(currentRoomId, createSystemMessage(username + " joined the chat"));
        System.out.println(username + " joined room: " + currentRoomId);
    }

    private void handleSendMessage(JsonObject jsonMessage) {
        if (currentRoomId == null || username == null) {
            return;
        }

        String content = jsonMessage.get("content").getAsString();
        if (content.trim().isEmpty()) {
            return;
        }

        String messageId = UUID.randomUUID().toString();
        Message msg = new Message(messageId, userId, username, content, currentRoomId);

        ChatRoom room = ChatServer.getChatRoomManager().getRoom(currentRoomId);
        if (room != null) {
            room.addMessage(msg);
        }

        JsonObject msgJson = new JsonObject();
        msgJson.addProperty("type", "MESSAGE");
        msgJson.addProperty("messageId", messageId);
        msgJson.addProperty("senderId", userId);
        msgJson.addProperty("senderName", username);
        msgJson.addProperty("content", content);
        msgJson.addProperty("timestamp", msg.getTimestamp());
        msgJson.addProperty("roomId", currentRoomId);

        broadcastToRoom(currentRoomId, msgJson.toString());
    }

    private void handleLeave(JsonObject jsonMessage) {
        String roomId = jsonMessage.has("roomId") ? jsonMessage.get("roomId").getAsString() : currentRoomId;
        removeUserFromRoom(roomId, "left the chat");
    }

    private void handleGetUsers(JsonObject jsonMessage) {
        String roomId = jsonMessage.get("roomId").getAsString();
        ChatRoom room = ChatServer.getChatRoomManager().getRoom(roomId);

        JsonObject response = new JsonObject();
        response.addProperty("type", "USERS_LIST");
        response.addProperty("roomId", roomId);

        if (room != null) {
            String usersList = gson.toJson(room.getUserIds());
            response.addProperty("users", usersList);
            response.addProperty("userCount", room.getUserCount());
        }

        sendMessage(response.toString());
    }

    private void handleGetHistory(JsonObject jsonMessage) {
        String roomId = jsonMessage.get("roomId").getAsString();
        ChatRoom room = ChatServer.getChatRoomManager().getRoom(roomId);

        JsonObject response = new JsonObject();
        response.addProperty("type", "MESSAGE_HISTORY");
        response.addProperty("roomId", roomId);

        if (room != null) {
            String history = gson.toJson(room.getMessageHistory());
            response.addProperty("messages", history);
        }

        sendMessage(response.toString());
    }

    private void broadcastToRoom(String roomId, String message) {
        ChatRoom room = ChatServer.getChatRoomManager().getRoom(roomId);
        if (room != null) {
            for (ChatClientConnection client : room.getAllUsers()) {
                client.sendMessage(message);
            }
        }
    }

    private String createSystemMessage(String content) {
        JsonObject msgJson = new JsonObject();
        msgJson.addProperty("type", "SYSTEM_MESSAGE");
        msgJson.addProperty("content", content);
        msgJson.addProperty("timestamp", java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));
        return msgJson.toString();
    }

    public void onDisconnect() {
        removeUserFromRoom(currentRoomId, "disconnected");
    }

    private void removeUserFromRoom(String roomId, String reasonSuffix) {
        if (roomId == null) {
            return;
        }

        ChatRoom room = ChatServer.getChatRoomManager().getRoom(roomId);
        if (room != null) {
            room.removeUser(userId);
        }

        if (username != null) {
            broadcastToRoom(roomId, createSystemMessage(username + " " + reasonSuffix));
            System.out.println(username + " " + reasonSuffix + " room: " + roomId);
        }

        if (roomId.equals(currentRoomId)) {
            currentRoomId = null;
        }
    }

    @Override
    public void sendMessage(String message) {
        if (socket != null && socket.isOpen()) {
            socket.send(message);
        }
    }

    @Override
    public String getUserId() {
        return userId;
    }

    @Override
    public String getUsername() {
        return username;
    }
}