'use strict';

// ── State ──────────────────────────────────────────────────────────────────
const state = {
    token:       null,
    currentUser: null,
    currentRoom: null,
    stompClient: null,
    subscription: null,
    members:     [],        // members of current room
    allUsers:    new Map(), // userId -> UserDto
};

// ── DOM refs ───────────────────────────────────────────────────────────────
const $ = id => document.getElementById(id);

const authScreen    = $('authScreen');
const appShell      = $('appShell');
const loginForm     = $('loginForm');
const registerForm  = $('registerForm');
const loginError    = $('loginError');
const registerError = $('registerError');
const roomList      = $('roomList');
const chatPanel     = $('chatPanel');
const emptyState    = $('emptyState');
const messages      = $('messages');
const messageInput  = $('messageInput');
const sendBtn       = $('sendBtn');
const roomTitle     = $('roomTitle');
const roomDesc      = $('roomDescription');
const connBadge     = $('connectionBadge');
const memberCount   = $('memberCountBadge');
const selfAvatar    = $('selfAvatar');
const selfName      = $('selfDisplayName');
const onlineList    = $('onlineList');
const offlineList   = $('offlineList');
const roomModal     = $('roomModal');
const toast         = $('toast');

// ── Auth tab switching ─────────────────────────────────────────────────────
document.querySelectorAll('.auth-tab').forEach(tab => {
    tab.addEventListener('click', () => {
        document.querySelectorAll('.auth-tab').forEach(t => t.classList.remove('active'));
        tab.classList.add('active');
        const target = tab.dataset.tab;
        loginForm.classList.toggle('hidden', target !== 'login');
        registerForm.classList.toggle('hidden', target !== 'register');
        loginError.classList.add('hidden');
        registerError.classList.add('hidden');
    });
});

// ── Auth: Login ────────────────────────────────────────────────────────────
loginForm.addEventListener('submit', async e => {
    e.preventDefault();
    const username = $('loginUsername').value.trim();
    const password = $('loginPassword').value;
    try {
        const data = await api('/auth/login', 'POST', { username, password });
        onAuthSuccess(data);
    } catch (err) {
        showFormError(loginError, err.message || 'Invalid credentials');
    }
});

// ── Auth: Register ─────────────────────────────────────────────────────────
registerForm.addEventListener('submit', async e => {
    e.preventDefault();
    const username    = $('regUsername').value.trim();
    const email       = $('regEmail').value.trim();
    const displayName = $('regDisplayName').value.trim();
    const password    = $('regPassword').value;
    try {
        const data = await api('/auth/register', 'POST', { username, email, password, displayName });
        onAuthSuccess(data);
    } catch (err) {
        showFormError(registerError, err.message || 'Registration failed');
    }
});

function onAuthSuccess(data) {
    state.token = data.token;
    state.currentUser = { id: data.userId, username: data.username, displayName: data.displayName, avatarColor: data.avatarColor };
    localStorage.setItem('nexus_token', data.token);
    bootApp();
}

// ── Boot ───────────────────────────────────────────────────────────────────
async function bootApp() {
    authScreen.classList.add('hidden');
    appShell.classList.remove('hidden');

    // Render self in sidebar footer
    setAvatar(selfAvatar, state.currentUser.displayName, state.currentUser.avatarColor);
    selfName.textContent = state.currentUser.displayName;

    await Promise.all([loadAllUsers(), loadRooms()]);
    connectPresenceWebSocket();
}

// ── WebSocket (global) ─────────────────────────────────────────────────────
function connectPresenceWebSocket() {
    if (state.stompClient) return;

    const client = new StompJs.Client({
        webSocketFactory: () => new SockJS('/ws'),
        connectHeaders: { Authorization: `Bearer ${state.token}` },
        reconnectDelay: 4000,
        onConnect: () => {
            // Presence channel
            client.subscribe('/topic/presence', frame => {
                const user = JSON.parse(frame.body);
                state.allUsers.set(user.id, user);
                renderMembers();
            });

            // If we were in a room before reconnect
            if (state.currentRoom) {
                subscribeToRoom(state.currentRoom.id);
                setConnected(true);
            }
        },
        onDisconnect: () => setConnected(false),
        onStompError: () => setConnected(false),
    });

    client.activate();
    state.stompClient = client;
}

function subscribeToRoom(roomId) {
    if (state.subscription) {
        state.subscription.unsubscribe();
        state.subscription = null;
    }
    if (!state.stompClient?.connected) return;

    state.subscription = state.stompClient.subscribe(`/topic/room/${roomId}`, frame => {
        const msg = JSON.parse(frame.body);
        appendMessage(msg, true);
    });

    setConnected(state.stompClient.connected);
}

// ── Rooms ──────────────────────────────────────────────────────────────────
async function loadRooms() {
    const rooms = await api('/rooms');
    renderRooms(rooms);
}

function renderRooms(rooms) {
    roomList.innerHTML = '';
    rooms.forEach(room => {
        const li = document.createElement('li');
        li.dataset.id = room.id;

        const hash = document.createElement('span');
        hash.className = 'hash';
        hash.textContent = '#';

        const name = document.createElement('span');
        name.textContent = room.name;

        li.appendChild(hash);
        li.appendChild(name);

        if (!room.member) {
            const badge = document.createElement('span');
            badge.className = 'room-badge';
            badge.textContent = 'Join';
            li.appendChild(badge);
        }

        if (state.currentRoom?.id === room.id) li.classList.add('active');
        li.addEventListener('click', () => openRoom(room));
        roomList.appendChild(li);
    });
}

async function openRoom(room) {
    if (!room.member) {
        await api(`/rooms/${room.id}/join`, 'POST');
        room.member = true;
        await loadRooms();
    }

    if (state.currentRoom?.id === room.id) return;

    state.currentRoom = room;

    // Update active state in list
    document.querySelectorAll('#roomList li').forEach(li =>
        li.classList.toggle('active', Number(li.dataset.id) === room.id));

    roomTitle.textContent = room.name;
    roomDesc.textContent  = room.description || '';
    messageInput.placeholder = `Message #${room.name}`;

    emptyState.classList.add('hidden');
    chatPanel.classList.remove('hidden');

    messages.innerHTML = '';
    setConnected(false);
    enableInput(false);

    // Subscribe WebSocket
    if (state.stompClient?.connected) {
        subscribeToRoom(room.id);
        setConnected(true);
    }

    // Load members and history in parallel
    await Promise.all([loadRoomMembers(room.id), loadHistory(room.id)]);
    enableInput(true);
    messageInput.focus();
}

async function loadRoomMembers(roomId) {
    const members = await api(`/rooms/${roomId}/members`);
    state.members = members;
    renderMembers();
    memberCount.textContent = `${members.length} member${members.length !== 1 ? 's' : ''}`;
}

async function loadAllUsers() {
    const users = await api('/users');
    users.forEach(u => state.allUsers.set(u.id, u));
}

// ── Members Panel ──────────────────────────────────────────────────────────
function renderMembers() {
    const memberIds = new Set(state.members.map(m => m.id));

    const online  = state.members.filter(m => {
        const live = state.allUsers.get(m.id);
        return live ? live.online : m.online;
    });
    const offline = state.members.filter(m => {
        const live = state.allUsers.get(m.id);
        return !(live ? live.online : m.online);
    });

    onlineList.innerHTML  = '';
    offlineList.innerHTML = '';

    online.forEach(m  => onlineList.appendChild(memberItem(m, true)));
    offline.forEach(m => offlineList.appendChild(memberItem(m, false)));
}

function memberItem(user, isOnline) {
    const li = document.createElement('li');
    li.className = 'member-item' + (user.id === state.currentUser.id ? ' is-self' : '');

    const av = document.createElement('div');
    av.className = 'avatar sm';
    av.style.background = user.avatarColor || '#6366f1';
    av.textContent = initials(user.displayName || user.username);

    const dot = document.createElement('span');
    dot.className = `presence-dot ${isOnline ? 'online' : 'offline'}`;

    const name = document.createElement('span');
    name.className = 'member-name';
    name.textContent = user.displayName || user.username;
    if (user.id === state.currentUser.id) name.textContent += ' (you)';

    li.appendChild(av);
    li.appendChild(dot);
    li.appendChild(name);
    return li;
}

// ── History ────────────────────────────────────────────────────────────────
async function loadHistory(roomId) {
    const history = await api(`/messages/${roomId}`);
    history.forEach(msg => appendMessage(msg, false));
    scrollToBottom();
}

// ── Render Message ─────────────────────────────────────────────────────────
let lastSenderId = null;

function appendMessage(msg, scroll) {
    if (msg.type === 'JOIN' || msg.type === 'LEAVE' || msg.type === 'SYSTEM') {
        const el = document.createElement('div');
        el.className = 'msg-system';
        el.textContent = msg.content;
        messages.appendChild(el);
        lastSenderId = null;
        if (scroll) scrollToBottom();
        return;
    }

    const isOwn     = msg.senderUsername === state.currentUser.username;
    const compact   = lastSenderId === msg.senderId;
    lastSenderId    = msg.senderId;

    const group = document.createElement('div');
    group.className = `msg-group${compact ? ' compact' : ''}`;

    const avatarCol = document.createElement('div');
    avatarCol.className = 'msg-avatar-col';

    if (compact) {
        const stub = document.createElement('div');
        stub.className = 'time-stub';
        stub.textContent = formatTime(msg.sentAt);
        avatarCol.appendChild(stub);
    } else {
        const av = document.createElement('div');
        av.className = 'avatar';
        av.style.background = msg.avatarColor || '#6366f1';
        av.textContent = initials(msg.senderDisplayName || msg.senderUsername || '?');
        avatarCol.appendChild(av);
    }

    const body = document.createElement('div');
    body.className = 'msg-body';

    if (!compact) {
        const header = document.createElement('div');
        header.className = 'msg-header';

        const sender = document.createElement('span');
        sender.className = 'msg-sender';
        sender.textContent = isOwn ? (state.currentUser.displayName || msg.senderDisplayName) : (msg.senderDisplayName || msg.senderUsername);

        const time = document.createElement('span');
        time.className = 'msg-time';
        time.textContent = formatTime(msg.sentAt);

        header.appendChild(sender);
        header.appendChild(time);
        body.appendChild(header);
    }

    const content = document.createElement('div');
    content.className = 'msg-content';
    content.textContent = msg.content;
    body.appendChild(content);

    group.appendChild(avatarCol);
    group.appendChild(body);
    messages.appendChild(group);

    if (scroll) scrollToBottom();
}

// ── Send Message ───────────────────────────────────────────────────────────
function sendMessage() {
    const content = messageInput.value.trim();
    if (!content || !state.currentRoom || !state.stompClient?.connected) return;

    state.stompClient.publish({
        destination: '/app/chat.send',
        body: JSON.stringify({ roomId: state.currentRoom.id, content }),
    });

    messageInput.value = '';
}

messageInput.addEventListener('keydown', e => {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendMessage(); }
});
sendBtn.addEventListener('click', sendMessage);

// ── Create Room Modal ──────────────────────────────────────────────────────
$('newRoomBtn').addEventListener('click', () => roomModal.classList.remove('hidden'));
$('cancelRoomBtn').addEventListener('click', () => roomModal.classList.add('hidden'));
roomModal.addEventListener('click', e => { if (e.target === roomModal) roomModal.classList.add('hidden'); });

$('createRoomBtn').addEventListener('click', async () => {
    const name = $('roomNameInput').value.trim();
    const description = $('roomDescInput').value.trim();
    if (!name) return;
    try {
        const room = await api('/rooms', 'POST', { name, description, type: 'PUBLIC' });
        roomModal.classList.add('hidden');
        $('roomNameInput').value = '';
        $('roomDescInput').value = '';
        showToast('Channel created!', 'success');
        await loadRooms();
        openRoom(room);
    } catch (err) {
        showToast(err.message || 'Failed to create channel', 'error');
    }
});

// ── Logout ─────────────────────────────────────────────────────────────────
$('logoutBtn').addEventListener('click', () => {
    if (state.stompClient) { state.stompClient.deactivate(); state.stompClient = null; }
    state.token = null;
    state.currentUser = null;
    state.currentRoom = null;
    state.subscription = null;
    localStorage.removeItem('nexus_token');
    appShell.classList.add('hidden');
    authScreen.classList.remove('hidden');
    messages.innerHTML = '';
    roomList.innerHTML = '';
});

// ── Helpers ────────────────────────────────────────────────────────────────
async function api(path, method = 'GET', body = null) {
    const opts = {
        method,
        headers: { 'Content-Type': 'application/json' },
    };
    if (state.token) opts.headers['Authorization'] = `Bearer ${state.token}`;
    if (body) opts.body = JSON.stringify(body);

    const res = await fetch(`/api${path}`, opts);
    const text = await res.text();
    const json = text ? JSON.parse(text) : {};

    if (!res.ok) throw new Error(json.error || `HTTP ${res.status}`);
    return json;
}

function setAvatar(el, name, color) {
    el.style.background = color || '#6366f1';
    el.textContent = initials(name);
}

function initials(name) {
    if (!name) return '?';
    return name.split(' ').map(p => p[0]).join('').slice(0, 2).toUpperCase();
}

function formatTime(iso) {
    if (!iso) return '';
    const d = new Date(iso);
    return d.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function scrollToBottom() {
    messages.scrollTop = messages.scrollHeight;
}

function setConnected(yes) {
    connBadge.textContent = yes ? '● Connected' : '● Connecting…';
    connBadge.className   = `conn-badge ${yes ? 'connected' : 'disconnected'}`;
    enableInput(yes);
}

function enableInput(yes) {
    messageInput.disabled = !yes;
    sendBtn.disabled = !yes;
}

function showFormError(el, msg) {
    el.textContent = msg;
    el.classList.remove('hidden');
}

let toastTimer = null;
function showToast(msg, type = 'info') {
    toast.textContent = msg;
    toast.className = `toast ${type}`;
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.add('hidden'), 3000);
}

// ── Auto-login from stored token ───────────────────────────────────────────
(async () => {
    const saved = localStorage.getItem('nexus_token');
    if (!saved) return;
    state.token = saved;
    try {
        const me = await api('/users/me');
        state.currentUser = me;
        state.token = saved;
        bootApp();
    } catch {
        localStorage.removeItem('nexus_token');
        state.token = null;
    }
})();
