package com.chatapp.server;

import com.chatapp.models.ChatRoom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ChatRoomManager {
    private Map<String, ChatRoom> rooms;

    public ChatRoomManager() {
        this.rooms = new ConcurrentHashMap<>();
    }

    public ChatRoom getOrCreateRoom(String roomId, String roomName) {
        return rooms.computeIfAbsent(roomId, k -> new ChatRoom(roomId, roomName));
    }

    public ChatRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }

    public void deleteRoom(String roomId) {
        rooms.remove(roomId);
    }

    public Map<String, ChatRoom> getAllRooms() {
        return new ConcurrentHashMap<>(rooms);
    }

    public int getRoomCount() {
        return rooms.size();
    }
}
