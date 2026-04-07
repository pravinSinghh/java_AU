package com.chatapp.server;

import com.chatapp.models.ChatRoom;
import com.chatapp.models.Message;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.*;
import java.net.Socket;
import java.util.UUID;

public class ClientHandler extends Thread implements ChatClientConnection {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String userId;
    private String username;
    private String currentRoomId;
    private Gson gson = new Gson();
    private volatile boolean running = true;

    public ClientHandler(Socket socket, ChatRoomManager roomManager) {
        this.socket = socket;
        this.userId = UUID.randomUUID().toString();
        ChatServer.setChatRoomManager(roomManager);

        try {
            this.out = new PrintWriter(socket.getOutputStream(), true);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        try {
            String message;
            while (running && (message = in.readLine()) != null) {
                handleMessage(message);
            }
        } catch (IOException e) {
            System.out.println("Client disconnected: " + username);
        } finally {
            disconnect();
        }
    }

    private void handleMessage(String message) {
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

        // Send confirmation to client
        JsonObject response = new JsonObject();
        response.addProperty("type", "JOIN_SUCCESS");
        response.addProperty("userId", userId);
        response.addProperty("username", username);
        response.addProperty("roomId", currentRoomId);
        sendMessage(response.toString());

        // Broadcast user joined to all clients in room
        broadcastToRoom(currentRoomId, createSystemMessage(username + " joined the chat"), true);

        System.out.println(username + " joined room: " + currentRoomId);
    }

    private void handleSendMessage(JsonObject jsonMessage) {
        String content = jsonMessage.get("content").getAsString();
        
        if (content.trim().isEmpty()) {
            return;
        }

        String messageId = UUID.randomUUID().toString();
        Message msg = new Message(messageId, userId, username, content, currentRoomId);

        // Store in room history
        ChatRoom room = ChatServer.getChatRoomManager().getRoom(currentRoomId);
        if (room != null) {
            room.addMessage(msg);
        }

        // Create JSON response
        JsonObject msgJson = new JsonObject();
        msgJson.addProperty("type", "MESSAGE");
        msgJson.addProperty("messageId", messageId);
        msgJson.addProperty("senderId", userId);
        msgJson.addProperty("senderName", username);
        msgJson.addProperty("content", content);
        msgJson.addProperty("timestamp", msg.getTimestamp());
        msgJson.addProperty("roomId", currentRoomId);

        // Broadcast to all clients in room
        broadcastToRoom(currentRoomId, msgJson.toString(), false);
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

    private void broadcastToRoom(String roomId, String message, boolean isSystemMessage) {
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

    public void sendMessage(String message) {
        if (out != null && !out.checkError()) {
            out.println(message);
        }
    }

    private void disconnect() {
        running = false;

        removeUserFromRoom(currentRoomId, "disconnected");

        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            if (in != null) {
                in.close();
            }
            if (out != null) {
                out.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getCurrentRoomId() {
        return currentRoomId;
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
            broadcastToRoom(roomId, createSystemMessage(username + " " + reasonSuffix), true);
            System.out.println(username + " " + reasonSuffix + " room: " + roomId);
        }

        if (roomId.equals(currentRoomId)) {
            currentRoomId = null;
        }
    }
}
