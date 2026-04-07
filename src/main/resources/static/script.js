class ChatClient {
    constructor() {
        this.socket = null;
        this.reconnectTimer = null;
        this.manualDisconnect = false;
        this.userId = null;
        this.username = null;
        this.currentRoomId = null;
        this.connected = false;
        this.messageBuffer = [];
        this.reconnectAttempts = 0;
        this.maxReconnectAttempts = 5;
        this.reconnectDelay = 2000;
        
        this.initializeUI();
    }

    initializeUI() {
        // DOM Elements
        this.loginSection = document.getElementById('loginSection');
        this.chatSection = document.getElementById('chatSection');
        this.usernameInput = document.getElementById('usernameInput');
        this.roomInput = document.getElementById('roomInput');
        this.customRoomInput = document.getElementById('customRoomInput');
        this.customRoomDiv = document.getElementById('customRoomDiv');
        this.joinBtn = document.getElementById('joinBtn');
        this.leaveBtn = document.getElementById('leaveBtn');
        this.messageInput = document.getElementById('messageInput');
        this.sendBtn = document.getElementById('sendBtn');
        this.messagesContainer = document.getElementById('messagesContainer');
        this.welcomeCard = document.getElementById('welcomeCard');
        this.usersList = document.getElementById('usersList');
        this.sidebar = document.getElementById('sidebar');
        this.toggleUsersBtn = document.getElementById('toggleUsersBtn');
        this.roomNameDisplay = document.getElementById('roomNameDisplay');
        this.roomTagDisplay = document.getElementById('roomTagDisplay');
        this.messageCountStat = document.getElementById('messageCountStat');
        this.yourCountStat = document.getElementById('yourCountStat');
        this.themeStat = document.getElementById('themeStat');
        this.lastActivityStat = document.getElementById('lastActivityStat');
        this.roomPulseText = document.getElementById('roomPulseText');
        this.userCountDisplay = document.getElementById('userCountDisplay');
        this.currentUserDisplay = document.getElementById('currentUserDisplay');
        this.connectionStatus = document.getElementById('connectionStatus');
        this.statusText = document.getElementById('statusText');
        this.loginError = document.getElementById('loginError');
        this.totalMessageCount = 0;
        this.yourMessageCount = 0;

        // Event Listeners
        this.joinBtn.addEventListener('click', () => this.joinChat());
        this.leaveBtn.addEventListener('click', () => this.leaveChat());
        this.sendBtn.addEventListener('click', () => this.sendMessage());
        this.messageInput.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') this.sendMessage();
        });
        this.roomInput.addEventListener('change', () => {
            const isCustom = this.roomInput.value === 'custom';
            this.customRoomDiv.style.display = isCustom ? 'block' : 'none';

            if (!isCustom) {
                this.applyRoomTheme(this.roomInput.value);
            }
        });
        this.toggleUsersBtn.addEventListener('click', () => this.toggleUsersPanel());
        this.usernameInput.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') this.joinChat();
        });

        window.addEventListener('resize', () => this.handleViewportChange());

        this.handleViewportChange();

        this.applyRoomTheme('general');
    }

    handleViewportChange() {
        if (window.innerWidth <= 980) {
            this.sidebar.classList.add('collapsed');
            return;
        }

        this.sidebar.classList.remove('collapsed');
    }

    joinChat() {
        const username = this.usernameInput.value.trim();
        let roomId = this.roomInput.value;

        if (!username) {
            this.showLoginError('Please enter a username');
            return;
        }

        if (roomId === 'custom') {
            roomId = this.customRoomInput.value.trim().toLowerCase().replace(/\s+/g, '-');
            if (!roomId) {
                this.showLoginError('Please enter a custom room name');
                return;
            }
        }

        this.username = username;
        this.currentRoomId = roomId;
        this.loginError.style.display = 'none';
        this.updateRoomLabels(roomId);

        this.connect();
    }

    connect() {
        this.manualDisconnect = false;
        this.updateConnectionStatus(false);
        
        // Connect to socket server
        try {
            const wsHost = window.location.hostname || 'localhost';
            const wsProtocol = window.location.protocol === 'https:' ? 'wss' : 'ws';
            const wsPort = window.CHAT_WS_PORT || '9999';
            this.socket = new WebSocket(`${wsProtocol}://${wsHost}:${wsPort}`);
            
            this.socket.onopen = () => {
                console.log('Socket connected');
                this.connected = true;
                this.reconnectAttempts = 0;
                this.updateConnectionStatus(true);
                
                // Send join message
                this.send({
                    type: 'JOIN',
                    username: this.username,
                    roomId: this.currentRoomId
                });
                
                // Flush message buffer
                this.messageBuffer.forEach(msg => this.socket.send(JSON.stringify(msg)));
                this.messageBuffer = [];
            };

            this.socket.onmessage = (event) => {
                this.handleServerMessage(event.data);
            };

            this.socket.onerror = (event) => {
                console.error('Socket error:', event);
                this.updateConnectionStatus(false);
            };

            this.socket.onclose = () => {
                console.log('Socket closed');
                this.connected = false;
                this.updateConnectionStatus(false);

                if (this.manualDisconnect) {
                    return;
                }
                
                // Attempt to reconnect
                if (this.reconnectAttempts < this.maxReconnectAttempts) {
                    this.reconnectAttempts++;
                    const delay = this.reconnectDelay * Math.pow(1.5, this.reconnectAttempts - 1);
                    console.log(`Attempting to reconnect in ${delay}ms... (attempt ${this.reconnectAttempts}/${this.maxReconnectAttempts})`);
                    this.reconnectTimer = setTimeout(() => this.connect(), delay);
                } else {
                    this.showLoginError('Connection to chat server failed. Make sure port 9999 is reachable on the host machine and allowed by firewall.');
                    this.addSystemMessage('⚠️ Real-time connection lost. Please rejoin after confirming network/firewall settings.');
                }
            };
        } catch (error) {
            console.error('Unable to create WebSocket:', error);
            this.showLoginError('This browser could not start a WebSocket connection. Please try a different browser or device.');
            return;
        }

        // Show chat section
        this.loginSection.classList.remove('active');
        this.chatSection.classList.add('active');
        this.currentUserDisplay.textContent = 'You: ' + this.username;
        this.messageInput.focus();
    }

    handleServerMessage(data) {
        try {
            const message = JSON.parse(data);
            
            switch (message.type) {
                case 'JOIN_SUCCESS':
                    this.userId = message.userId;
                    this.addSystemMessage(`✅ Welcome ${message.username}! You joined the room.`);
                    this.getUsers();
                    this.getHistory();
                    break;
                case 'MESSAGE':
                    this.displayMessage(message);
                    this.getUsers();
                    break;
                case 'SYSTEM_MESSAGE':
                    this.addSystemMessage(message.content);
                    this.getUsers();
                    break;
                case 'REMOVE_USER_MESSAGES':
                    this.addSystemMessage(`👋 ${message.senderName || 'User'} left the room.`);
                    this.removeMessagesBySender(message.senderId);
                    this.getUsers();
                    break;
                case 'USERS_LIST':
                    this.displayUsersList(message.users, message.userCount);
                    break;
                case 'MESSAGE_HISTORY':
                    this.displayMessageHistory(message.messages);
                    break;
                default:
                    console.log('Unknown message type:', message.type);
            }
        } catch (error) {
            console.error('Error handling server message:', error, data);
        }
    }

    displayMessage(message) {
        this.hideWelcomeCard();
        const isOwn = message.senderId === this.userId;
        const messageDiv = document.createElement('div');
        messageDiv.className = `message ${isOwn ? 'own' : 'other'}`;
        messageDiv.dataset.senderId = message.senderId || '';
        messageDiv.dataset.messageId = message.messageId || '';
        
        const bubble = document.createElement('div');
        bubble.className = 'message-bubble';
        
        if (!isOwn) {
            const sender = document.createElement('div');
            sender.className = 'message-sender';
            sender.textContent = message.senderName;
            bubble.appendChild(sender);
        }
        
        const content = document.createElement('div');
        content.textContent = message.content;
        bubble.appendChild(content);
        
        const time = document.createElement('div');
        time.className = 'message-time';
        time.textContent = message.timestamp;
        bubble.appendChild(time);
        
        messageDiv.appendChild(bubble);
        this.messagesContainer.appendChild(messageDiv);

        this.totalMessageCount += 1;
        if (isOwn) {
            this.yourMessageCount += 1;
        }
        this.updateStats(message.timestamp || '--');
        this.roomPulseText.textContent = isOwn
            ? 'Room pulse: your message just landed'
            : `Room pulse: ${message.senderName || 'Someone'} sent a message`;
        
        // Scroll to bottom
        this.scrollToBottom();
    }

    displayMessageHistory(messagesJson) {
        try {
            const messages = Array.isArray(messagesJson)
                ? messagesJson
                : JSON.parse(messagesJson || '[]');
            this.messagesContainer.innerHTML = '';

            if (this.welcomeCard) {
                this.messagesContainer.appendChild(this.welcomeCard);
            }

            if (!messages.length) {
                if (this.welcomeCard) {
                    this.welcomeCard.classList.remove('hidden');
                }
                this.totalMessageCount = 0;
                this.yourMessageCount = 0;
                this.updateStats('--');
                this.roomPulseText.textContent = 'Room pulse: waiting for messages';
                return;
            }

            this.hideWelcomeCard();
            this.totalMessageCount = 0;
            this.yourMessageCount = 0;
            
            messages.forEach(msg => {
                if (msg.messageId) {
                    this.displayMessage(msg);
                }
            });
        } catch (error) {
            console.error('Error displaying message history:', error);
        }
    }

    addSystemMessage(content) {
        this.hideWelcomeCard();
        const messageDiv = document.createElement('div');
        messageDiv.className = 'message system';
        
        const bubble = document.createElement('div');
        bubble.className = 'message-bubble';
        bubble.textContent = content;
        
        messageDiv.appendChild(bubble);
        this.messagesContainer.appendChild(messageDiv);
        this.roomPulseText.textContent = `Room pulse: ${content}`;
        this.updateStats(this.currentTime());
        
        this.scrollToBottom();
    }

    displayUsersList(usersJson, userCount) {
        try {
            const users = Array.isArray(usersJson)
                ? usersJson
                : JSON.parse(usersJson || '[]');
            this.usersList.innerHTML = '';
            const userCountText = userCount + ' user' + (userCount !== 1 ? 's' : '') + ' online';
            this.userCountDisplay.textContent = userCountText;
            
            if (users.length === 0) {
                const emptyMsg = document.createElement('div');
                emptyMsg.className = 'user-item empty-users';
                emptyMsg.innerHTML = '<em>No other users in this room</em>';
                this.usersList.appendChild(emptyMsg);
                return;
            }
            
            users.forEach((userId, index) => {
                const userItem = document.createElement('div');
                userItem.className = 'user-item';
                const shortId = userId.slice(0, 6);
                const displayName = userId === this.userId ? `${this.username} (you)` : `Guest-${shortId}`;
                userItem.innerHTML = '<span class="status-dot"></span><span class="user-name">' + displayName + '</span>';
                userItem.title = userId;
                this.usersList.appendChild(userItem);
            });
        } catch (error) {
            console.error('Error displaying users list:', error);
            this.usersList.innerHTML = '<div class="user-item error-users"><em>Error loading users</em></div>';
        }
    }

    sendMessage() {
        const content = this.messageInput.value.trim();
        
        if (!content) {
            return;
        }

        if (!this.connected) {
            this.addSystemMessage('⚠️ Not connected to server. Please wait...');
            return;
        }

        this.send({
            type: 'SEND_MESSAGE',
            content: content,
            roomId: this.currentRoomId
        });

        this.messageInput.value = '';
        this.messageInput.focus();
    }

    send(message) {
        if (this.connected && this.socket) {
            if (this.socket.send) {
                try {
                    this.socket.send(JSON.stringify(message));
                } catch (error) {
                    console.error('Error sending message:', error);
                    this.messageBuffer.push(message);
                }
            }
        } else {
            this.messageBuffer.push(message);
        }
    }

    getUsers() {
        this.send({
            type: 'GET_USERS',
            roomId: this.currentRoomId
        });
    }

    getHistory() {
        this.send({
            type: 'GET_HISTORY',
            roomId: this.currentRoomId
        });
    }

    leaveChat() {
        this.manualDisconnect = true;
        if (this.reconnectTimer) {
            clearTimeout(this.reconnectTimer);
            this.reconnectTimer = null;
        }

        if (this.socket) {
            this.send({
                type: 'LEAVE',
                roomId: this.currentRoomId
            });
            
            this.socket.close();
        }

        this.connected = false;
        this.chatSection.classList.remove('active');
        this.loginSection.classList.add('active');
        this.messageInput.value = '';
        this.messagesContainer.innerHTML = '';
        if (this.welcomeCard) {
            this.messagesContainer.appendChild(this.welcomeCard);
            this.welcomeCard.classList.remove('hidden');
        }
        this.usersList.innerHTML = '';
        this.totalMessageCount = 0;
        this.yourMessageCount = 0;
        this.updateStats('--');
        this.roomPulseText.textContent = 'Room pulse: waiting for messages';
        this.updateConnectionStatus(false);
        this.applyRoomTheme('general');
    }

    toggleUsersPanel() {
        this.sidebar.classList.toggle('collapsed');
    }

    hideWelcomeCard() {
        if (this.welcomeCard) {
            this.welcomeCard.classList.add('hidden');
        }
    }

    updateRoomLabels(roomId) {
        const words = roomId.replace(/-/g, ' ').trim();
        const pretty = words.replace(/\b\w/g, (ch) => ch.toUpperCase()) || 'General Chat';
        this.roomNameDisplay.textContent = pretty;
        this.roomTagDisplay.textContent = roomId;
        this.applyRoomTheme(roomId);
    }

    applyRoomTheme(roomId) {
        const knownThemes = ['general', 'tech', 'casual', 'gaming'];
        const theme = knownThemes.includes(roomId) ? roomId : 'general';
        const themeName = theme.charAt(0).toUpperCase() + theme.slice(1);

        document.body.setAttribute('data-room-theme', theme);
        this.themeStat.textContent = themeName;
    }

    removeMessagesBySender(senderId) {
        const senderMessages = this.messagesContainer.querySelectorAll(`.message[data-senderId="${senderId}"]`);
        senderMessages.forEach((msgEl) => {
            msgEl.classList.add('removing');
            setTimeout(() => msgEl.remove(), 220);
        });

        setTimeout(() => {
            const visibleMessages = this.messagesContainer.querySelectorAll('.message.own, .message.other');
            if (!visibleMessages.length && this.welcomeCard) {
                this.welcomeCard.classList.remove('hidden');
                this.roomPulseText.textContent = 'Room pulse: waiting for messages';
            }
            this.recalculateStatsFromDom();
        }, 240);
    }

    recalculateStatsFromDom() {
        const messageNodes = this.messagesContainer.querySelectorAll('.message.own, .message.other');
        const ownNodes = this.messagesContainer.querySelectorAll('.message.own');
        this.totalMessageCount = messageNodes.length;
        this.yourMessageCount = ownNodes.length;
        this.updateStats(this.lastActivityStat.textContent || '--');
    }

    updateStats(lastActivity) {
        this.messageCountStat.textContent = String(this.totalMessageCount);
        this.yourCountStat.textContent = String(this.yourMessageCount);
        this.lastActivityStat.textContent = lastActivity;
    }

    currentTime() {
        const now = new Date();
        return now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    }

    scrollToBottom() {
        setTimeout(() => {
            this.messagesContainer.scrollTop = this.messagesContainer.scrollHeight;
        }, 10);
    }

    updateConnectionStatus(connected) {
        this.connectionStatus.style.display = connected ? 'flex' : 'none';
        this.statusText.textContent = connected ? 'Connected' : 'Disconnected';
        
        if (connected) {
            this.connectionStatus.classList.remove('disconnected');
        } else {
            this.connectionStatus.classList.add('disconnected');
        }
    }

    showLoginError(message) {
        this.loginError.textContent = message;
        this.loginError.style.display = 'block';
    }
}

// Initialize chat client when DOM is ready
document.addEventListener('DOMContentLoaded', () => {
    const chatClient = new ChatClient();
    
    // Prevent form submission on Enter in custom room input
    document.getElementById('customRoomInput').addEventListener('keypress', (e) => {
        if (e.key === 'Enter') {
            document.getElementById('joinBtn').click();
        }
    });
});
