/**
 * DARDESH دردش — Real-time Chat Server
 * Node.js + Express + Socket.IO
 * 
 * Features:
 * - Location-based chat rooms (Country/City hierarchy)
 * - Private messaging (DM)
 * - User sessions (guest + registered)
 * - Typing indicators
 * - Online user tracking per room
 * - Ignore/block support
 */

const express = require('express');
const http = require('http');
const { Server } = require('socket.io');
const cors = require('cors');
const path = require('path');
const { v4: uuidv4 } = require('uuid');

const app = express();
const server = http.createServer(app);

// ===== Socket.IO Setup =====
const io = new Server(server, {
  cors: {
    origin: '*',
    methods: ['GET', 'POST'],
  },
  pingTimeout: 60000,
  pingInterval: 25000,
});

// ===== Middleware =====
app.use(cors());
app.use(express.json());
app.use(express.static(path.join(__dirname, '.'))); // Serve frontend files

// ===== In-Memory State =====
const rooms = {};     // roomId -> { users: [], messages: [] }
const users = {};     // socketId -> { user, roomId }
const registered = JSON.parse(require('fs').existsSync('./users.json') 
  ? require('fs').readFileSync('./users.json', 'utf8') : '[]');

// ===== Helper Functions =====
function getRoom(roomId) {
  if (!rooms[roomId]) {
    rooms[roomId] = { users: [], messages: [], created: new Date() };
  }
  return rooms[roomId];
}

function getRoomUsers(roomId) {
  return getRoom(roomId).users;
}

function broadcastRoomUsers(roomId) {
  const room = getRoom(roomId);
  io.to(roomId).emit('roomUsers', {
    roomId,
    users: room.users,
    count: room.users.length,
  });
}

function saveUsers() {
  require('fs').writeFileSync('./users.json', JSON.stringify(registered, null, 2));
}

// ===== REST API =====
app.get('/api/rooms', (req, res) => {
  const summary = Object.entries(rooms).map(([id, room]) => ({
    id,
    userCount: room.users.length,
    messageCount: room.messages.length,
  }));
  res.json(summary);
});

app.post('/api/register', (req, res) => {
  const { username, email, password, gender, country } = req.body;
  if (!username || !email || !password) {
    return res.status(400).json({ error: 'Missing fields' });
  }
  if (registered.find(u => u.username === username || u.email === email)) {
    return res.status(409).json({ error: 'Username or email already exists' });
  }
  const user = { id: uuidv4(), username, email, password, gender, country, createdAt: new Date() };
  registered.push(user);
  saveUsers();
  res.json({ success: true, user: { id: user.id, username, gender, country } });
});

app.post('/api/login', (req, res) => {
  const { username, password } = req.body;
  const found = registered.find(u => 
    (u.username === username || u.email === username) && u.password === password
  );
  if (!found) return res.status(401).json({ error: 'Invalid credentials' });
  res.json({ success: true, user: { id: found.id, username: found.username, gender: found.gender, country: found.country } });
});

// ===== Socket.IO Events =====
io.on('connection', (socket) => {
  console.log(`[${new Date().toISOString()}] Client connected: ${socket.id}`);

  // ----- REGISTER USER (for PMs before joining a room) -----
  socket.on('registerUser', (user) => {
    if (!user || !user.username) return;
    const existing = users[socket.id];
    users[socket.id] = {
      user: {
        id: user.id || socket.id,
        username: user.username,
        gender: user.gender || 'other',
        country: user.country || '',
        type: user.type || 'guest',
        socketId: socket.id,
      },
      roomId: existing ? existing.roomId : null,
    };
  });

  // ----- JOIN ROOM -----
  socket.on('joinRoom', ({ roomId, user }) => {
    if (!roomId || !user) return;
    
    // Leave current room if any
    const existing = users[socket.id];
    if (existing && existing.roomId) {
      leaveRoom(socket, existing.roomId);
    }
    
    // Join new room
    socket.join(roomId);
    
    const userObj = {
      id: user.id || socket.id,
      username: user.username,
      gender: user.gender || 'other',
      country: user.country || '',
      type: user.type || 'guest',
      socketId: socket.id,
      joinedAt: new Date(),
    };
    
    users[socket.id] = { user: userObj, roomId };
    const room = getRoom(roomId);
    room.users = room.users.filter(u => u.socketId !== socket.id && u.username !== userObj.username);
    room.users.push(userObj);
    
    // Notify room
    socket.to(roomId).emit('userJoin', { roomId, user: userObj });
    
    // Send room history (last 50 messages)
    const history = getRoom(roomId).messages.slice(-50);
    socket.emit('roomHistory', { roomId, messages: history });
    
    // Broadcast updated user list
    broadcastRoomUsers(roomId);
    
    console.log(`[Room] ${user.username} joined ${roomId}`);
  });

  // ----- LEAVE ROOM -----
  socket.on('leaveRoom', ({ roomId }) => {
    leaveRoom(socket, roomId);
  });

  // ----- MESSAGE -----
  socket.on('message', ({ roomId, text, user, fileData, replyTo, audible }) => {
    if (!roomId || !user || (!text && !fileData && !audible)) return;
    if (text && text.length > 1000) return; // limit message length
    
    const msg = {
      id: uuidv4(),
      roomId,
      user: {
        id: user.id,
        username: user.username,
        gender: user.gender,
        country: user.country,
      },
      text: (text || '').trim(),
      fileData: fileData || null,
      replyTo: replyTo || null,
      audible: audible || null,
      time: new Date(),
    };
    
    // Store message
    const room = getRoom(roomId);
    room.messages.push(msg);
    if (room.messages.length > 500) room.messages.shift(); // keep last 500
    
    // Broadcast to room
    io.to(roomId).emit('message', msg);
    
    console.log(`[Msg] ${user.username} in ${roomId}: ${(text || '[Media]').substring(0, 50)}`);
  });

  // ----- PRIVATE MESSAGE -----
  socket.on('pm', ({ to, text, from, fileData, replyTo, audible }) => {
    if (!to || !from || (!text && !fileData && !audible)) return;
    
    // Find target socket
    const targetSocket = Object.entries(users).find(([_, u]) => u.user.username.toLowerCase() === to.toLowerCase());
    if (targetSocket) {
      io.to(targetSocket[0]).emit('pm', {
        from,
        text: text || '',
        fileData: fileData || null,
        replyTo: replyTo || null,
        audible: audible || null,
        time: new Date(),
      });
    }
    
    console.log(`[PM] ${from.username} -> ${to}: ${(text || '[Media]').substring(0, 50)}`);
  });

  // ----- TYPING -----
  socket.on('typing', ({ roomId, user }) => {
    if (!roomId || !user) return;
    socket.to(roomId).emit('typing', { roomId, user });
  });

  // ----- BUZZ -----
  socket.on('buzz', ({ roomId, user }) => {
    if (!roomId || !user) return;
    socket.to(roomId).emit('buzz', { roomId, user });
  });

  // ----- DISCONNECT -----
  socket.on('disconnect', () => {
    const session = users[socket.id];
    if (session) {
      leaveRoom(socket, session.roomId);
      delete users[socket.id];
    }
    console.log(`[${new Date().toISOString()}] Client disconnected: ${socket.id}`);
  });
});

// ===== Helper: Leave Room =====
function leaveRoom(socket, roomId) {
  if (!roomId) return;
  
  socket.leave(roomId);
  
  const room = getRoom(roomId);
  const userSession = users[socket.id];
  if (!userSession) return;
  
  room.users = room.users.filter(u => u.socketId !== socket.id);
  
  io.to(roomId).emit('userLeave', {
    roomId,
    username: userSession.user.username,
    userId: userSession.user.id,
  });
  
  broadcastRoomUsers(roomId);
  
  console.log(`[Room] ${userSession.user.username} left ${roomId}`);
}

// ===== Start Server =====
const PORT = process.env.PORT || 3001;
server.listen(PORT, () => {
  console.log(`
╔══════════════════════════════════════════╗
║          DARDESH دردش Server             ║
║                                          ║
║  🚀 Running on http://localhost:${PORT}      ║
║  💬 Socket.IO enabled                    ║
║  🌍 Multi-region chat rooms ready        ║
╚══════════════════════════════════════════╝
  `);
});

module.exports = { app, server, io };
