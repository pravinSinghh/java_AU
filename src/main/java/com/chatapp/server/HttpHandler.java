package com.chatapp.server;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

public class HttpHandler extends Thread {
    private Socket socket;

    public HttpHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

            String requestLine = in.readLine();
            if (requestLine == null) {
                return;
            }

            System.out.println("HTTP Request: " + requestLine);

            String[] parts = requestLine.split(" ");
            String method = parts[0];
            String path = parts[1];

            // Skip headers
            String line;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                // Read headers
            }

            // Handle requests
            if (method.equals("GET")) {
                handleGetRequest(path, out);
            } else {
                send404(out);
            }

            out.flush();
            socket.close();
        } catch (IOException e) {
            System.out.println("HTTP Handler error: " + e.getMessage());
        }
    }

    private void handleGetRequest(String path, PrintWriter out) throws IOException {
        if (path.equals("/") || path.equals("/index.html")) {
            String content = loadFile("index.html");
            if (content != null) {
                sendResponse(out, 200, "text/html", content);
            } else {
                send404(out);
            }
        } else if (path.equals("/style.css")) {
            String content = loadFile("style.css");
            if (content != null) {
                sendResponse(out, 200, "text/css", content);
            } else {
                send404(out);
            }
        } else if (path.equals("/script.js")) {
            String content = loadFile("script.js");
            if (content != null) {
                sendResponse(out, 200, "application/javascript", content);
            } else {
                send404(out);
            }
        } else {
            send404(out);
        }
    }

    private String loadFile(String fileName) throws IOException {
        try {
            InputStream stream = getClass().getClassLoader().getResourceAsStream("static/" + fileName);
            if (stream != null) {
                try (InputStream in = stream) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }

            // Fallback for running directly from project root in development mode.
            return new String(Files.readAllBytes(Paths.get("src/main/resources/static/" + fileName)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("Could not load file: " + fileName);
            return null;
        }
    }

    private void sendResponse(PrintWriter out, int statusCode, String contentType, String content) {
        out.println("HTTP/1.1 " + statusCode + " OK");
        out.println("Content-Type: " + contentType + "; charset=UTF-8");
        out.println("Content-Length: " + content.getBytes(StandardCharsets.UTF_8).length);
        out.println("Connection: close");
        out.println("Access-Control-Allow-Origin: *");
        out.println();
        out.print(content);
    }

    private void send404(PrintWriter out) {
        String errorContent = "<html><body><h1>404 Not Found</h1></body></html>";
        out.println("HTTP/1.1 404 Not Found");
        out.println("Content-Type: text/html");
        out.println("Content-Length: " + errorContent.length());
        out.println("Connection: close");
        out.println();
        out.print(errorContent);
    }
}
