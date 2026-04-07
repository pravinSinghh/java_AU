# Java Socket Chat Application

A real-time web-based chat application built with Java Sockets for backend communication and a modern HTML5/CSS3/JavaScript frontend.

## Features

- **Real-time Chat**: Send and receive messages instantly
- **Multiple Chat Rooms**: Join different conversation rooms
- **User Management**: See who's online in your room
- **Message History**: View previous chat messages
- **Java Sockets**: Backend uses Java ServerSocket for efficient communication
- **Web Interface**: Responsive HTML5 frontend accessible in any browser
- **System Messages**: Get notified when users join/leave

## Project Structure

```
ChatApplication/
├── src/main/java/com/chatapp/
│   ├── models/
│   │   ├── User.java
│   │   ├── Message.java
│   │   └── ChatRoom.java
│   └── server/
│       ├── ChatServer.java
│       ├── ClientHandler.java
│       ├── ChatRoomManager.java
│       └── HttpHandler.java
├── src/main/resources/static/
│   ├── index.html
│   ├── style.css
│   └── script.js
├── pom.xml
└── README.md
```

## System Architecture

### Backend
- **ChatServer**: Main server that listens on port 9999 for socket connections and port 8080 for HTTP
- **ClientHandler**: Handles individual client connections using multithreading
- **ChatRoomManager**: Manages multiple chat rooms and user connections
- **HttpHandler**: Serves static web files (HTML, CSS, JS)

### Frontend
- **HTML**: Chat UI with login and messaging interface
- **CSS**: Modern, responsive styling with gradient design
- **JavaScript**: Client-side logic, socket communication, and UI updates

## Prerequisites

- Java 11 or higher
- Maven 3.6 or higher

## Build Instructions

### 1. Navigate to the project directory
```bash
cd "C:\Users\ASUS\OneDrive\Desktop\MCA\Sem 2\Java\ChatApplication"
```

### 2. Build the project
```bash
mvn clean package
```

This will:
- Download dependencies (GSON for JSON handling)
- Compile all Java classes
- Create a fat JAR with all dependencies included

The output JAR will be at: `target/java-chat-application-1.0.jar`

## Running the Application

### 1. Start the server
```bash
java -jar target/java-chat-application-1.0.jar
```

Or directly using Maven:
```bash
mvn exec:java -Dexec.mainClass="com.chatapp.server.ChatServer"
```

### 2. Access the web interface
Open your browser and navigate to:
```
http://localhost:8080
```

### 3. Join a chat room
- Enter your username
- Select a chat room (or create a custom one)
- Click "Join Chat"
- Start messaging!

## Usage

### Starting the Chat

1. **Login Page**:
   - Enter your username
   - Select a chat room from the dropdown
   - Click "Join Chat"

2. **Chat Interface**:
   - Type messages in the input field at the bottom
   - Click "Send" or press Enter to send message
   - See real-time updates from other users
   - View online users in the sidebar
   - System messages notify you of user join/leave events

### Available Chat Rooms

- **General Chat** - Default room for general discussion
- **Tech Discussion** - Technical topics
- **Casual Chat** - Casual conversation
- **Gaming** - Gaming related discussion
- **Custom Room** - Create your own room

## Technical Details

### Communication Protocol

The client sends JSON-formatted messages to the server over TCP sockets:

```json
{
  "type": "SEND_MESSAGE",
  "content": "Hello everyone!",
  "roomId": "general"
}
```

Server responses:
```json
{
  "type": "MESSAGE",
  "messageId": "unique-id",
  "senderId": "user-id",
  "senderName": "John",
  "content": "Hello everyone!",
  "timestamp": "14:30:45",
  "roomId": "general"
}
```

### Message Types

- **JOIN**: User joins a chat room
- **SEND_MESSAGE**: Send a message to the room
- **LEAVE**: User leaves the room
- **GET_USERS**: Request list of online users
- **GET_HISTORY**: Request message history
- **MESSAGE**: Incoming message from another user
- **SYSTEM_MESSAGE**: System notifications

### Threading Model

- Main server thread accepts new connections
- Each client connection runs in a separate thread pool
- Thread-safe map for managing concurrent user connections
- Message broadcasting to all users in a room

## Configuration

### Server Ports

- **Chat Socket Port**: 9999 (for client-server communication)
- **HTTP Port**: 8080 (for web interface and static files)

To change ports, modify the constants in `ChatServer.java`:
```java
private static final int SOCKET_PORT = 9999;
private static final int HTTP_PORT = 8080;
```

## Features Implemented

✅ Real-time messaging between multiple users
✅ Multiple chat rooms
✅ User online/offline notifications
✅ Message history per room
✅ Responsive web UI
✅ Java socket-based backend
✅ Thread-safe operations
✅ JSON-based communication protocol

## Potential Enhancements

- Private messaging between users
- User authentication and login
- Database integration for persistent storage
- Direct WebSocket support
- File sharing capabilities
- Emoji support
- Message editing and deletion
- User avatars and profiles
- Room permissions and moderation

## Troubleshooting

### Port Already in Use

If port 9999 or 8080 is already in use, you can either:
1. Kill the process using that port
2. Change the port in `ChatServer.java`

### Connection Issues

- Check that the server is running
- Ensure firewall allows connections to ports 9999 and 8080
- Check browser console for error messages (F12)

### Build Errors

- Ensure Java 11+ is installed: `java -version`
- Ensure Maven is installed: `mvn -version`
- Run `mvn clean` before rebuilding

## Future Development

This application can be extended with:
- Spring Boot for easier web server integration
- WebSocket support for better real-time communication
- Angular/React frontend for more advanced UI
- MySQL/MongoDB for persistent message storage
- Docker containerization for easy deployment

## License

This is a sample educational project. Feel free to modify and distribute as needed.

## Support

For issues or questions, check the Java console output for error messages and ensure all ports are available.
