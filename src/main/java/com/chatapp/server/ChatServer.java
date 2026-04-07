package com.chatapp.server;

import java.io.*;
import java.net.*;
import java.util.Enumeration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

public class ChatServer {
    private static final int SOCKET_PORT = 9999;
    private static final int HTTP_PORT = 8080;
    private static ChatRoomManager chatRoomManager;
    private ChatWebSocketServer webSocketServer;
    private ServerSocket httpServerSocket;
    private ExecutorService executorService;
    private volatile boolean running = true;

    public ChatServer() {
        chatRoomManager = new ChatRoomManager();
        executorService = Executors.newFixedThreadPool(50);
        
        // Create initial chat room
        chatRoomManager.getOrCreateRoom("general", "General Chat");
    }

    public void start() {
        try {
            webSocketServer = new ChatWebSocketServer(new InetSocketAddress("0.0.0.0", SOCKET_PORT));
            webSocketServer.start();
            System.out.println("WebSocket Chat Server started on port " + SOCKET_PORT);

            // Start HTTP Server in a separate thread
            Thread httpServerThread = new Thread(this::startHttpServer);
            httpServerThread.setDaemon(true);
            httpServerThread.start();

            while (running) {
                Thread.sleep(500);
            }
        } catch (InterruptedException e) {
            System.out.println("Server error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            stop();
        }
    }

    private void startHttpServer() {
        try {
            httpServerSocket = new ServerSocket();
            httpServerSocket.bind(new InetSocketAddress("0.0.0.0", HTTP_PORT));
            System.out.println("HTTP Server started on port " + HTTP_PORT);
            System.out.println("Access the chat at http://localhost:" + HTTP_PORT);
            printLanAccessHints();

            while (running) {
                Socket clientSocket = httpServerSocket.accept();
                executorService.execute(new HttpHandler(clientSocket));
            }
        } catch (IOException e) {
            System.out.println("HTTP Server error: " + e.getMessage());
        }
    }

    public void stop() {
        running = false;
        try {
            if (webSocketServer != null) {
                webSocketServer.stop();
            }
            if (httpServerSocket != null && !httpServerSocket.isClosed()) {
                httpServerSocket.close();
            }
            executorService.shutdown();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static class ChatWebSocketServer extends WebSocketServer {
        private final Map<WebSocket, WebSocketClientHandler> clients = new ConcurrentHashMap<>();

        public ChatWebSocketServer(InetSocketAddress address) {
            super(address);
        }

        @Override
        public void onOpen(WebSocket conn, ClientHandshake handshake) {
            clients.put(conn, new WebSocketClientHandler(conn));
            System.out.println("WebSocket client connected: " + conn.getRemoteSocketAddress());
        }

        @Override
        public void onClose(WebSocket conn, int code, String reason, boolean remote) {
            WebSocketClientHandler handler = clients.remove(conn);
            if (handler != null) {
                handler.onDisconnect();
            }
            System.out.println("WebSocket client disconnected: " + reason);
        }

        @Override
        public void onMessage(WebSocket conn, String message) {
            WebSocketClientHandler handler = clients.get(conn);
            if (handler != null) {
                handler.handleMessage(message);
            }
        }

        @Override
        public void onError(WebSocket conn, Exception ex) {
            System.out.println("WebSocket error: " + ex.getMessage());
        }

        @Override
        public void onStart() {
            System.out.println("WebSocket server is ready for connections.");
        }
    }

    public static ChatRoomManager getChatRoomManager() {
        return chatRoomManager;
    }

    private void printLanAccessHints() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();

                if (!networkInterface.isUp() || networkInterface.isLoopback() || networkInterface.isVirtual()) {
                    continue;
                }

                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        System.out.println("LAN access URL: http://" + address.getHostAddress() + ":" + HTTP_PORT);
                    }
                }
            }
        } catch (SocketException e) {
            System.out.println("Unable to enumerate LAN interfaces: " + e.getMessage());
        }
    }

    public static void setChatRoomManager(ChatRoomManager manager) {
        chatRoomManager = manager;
    }

    public static void main(String[] args) {
        ChatServer server = new ChatServer();
        server.start();
    }
}
