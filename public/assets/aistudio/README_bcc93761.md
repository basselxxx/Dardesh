# DARDESH دردش 💬

**تطبيق الدردشة العربي المميز** — Premium Arabic Chat App

A beautiful, Yahoo Messenger-inspired chat application with location-based group rooms and private messaging.

---

## ✨ Features

- 🌍 **Location-based rooms** — World → Country → City hierarchy
- 💬 **Group chat** — real-time messaging in room
- 🔒 **Private messaging** — 1-on-1 DMs from any room
- 👤 **Guest login** — no registration required
- 📝 **Member accounts** — register and save your profile
- 😊 **Emoji picker** — full emoji support
- 📷 **Image sharing** — send images in chat
- 🚫 **Ignore/Block** — block annoying users
- 🔔 **Sound notifications** — Yahoo Messenger-style sounds
- 🌙 **Dark/Light theme** — toggle between themes
- 👥 **User list** — see who's online in each room
- 🎴 **Profile cards** — view user profiles
- 📱 **PWA** — installable as a mobile app

---

## 🚀 Setup

### Frontend Only (No backend needed)
Just open `index.html` in a browser — it runs in simulation mode.

### Full Real-time Backend

**Prerequisites**: Node.js 18+

```bash
# Install dependencies
npm install

# Start server (serves frontend + handles real-time)
npm start

# Development mode (auto-restart)
npm run dev
```

Then open: **http://localhost:3001**

---

## 📁 Project Structure

```
DARDESH/
├── index.html      ← Main app (frontend, PWA)
├── server.js       ← Node.js + Socket.IO backend
├── package.json    ← Backend dependencies
├── manifest.json   ← PWA manifest
├── sw.js           ← Service Worker (offline support)
├── logo.png        ← App logo
└── README.md       ← This file
```

---

## 🎨 Design

| Token | Value |
|-------|-------|
| Primary | Violet `#7c3aed` |
| Accent | Gold `#f59e0b` |
| Background | Dark `#0a0a1a` |
| Font | Noto Kufi Arabic + Outfit |
| Style | Glassmorphism + Dark mode |

Inspired by **Yahoo Messenger** (nostalgia) + **2026 premium design**.

---

## 🌍 Room Hierarchy

```
World
├── الوطن العربي (Arab World)
│   ├── 🇸🇦 Saudi Arabia
│   │   ├── الغرفة الرئيسية (Main Room)
│   │   ├── الرياض (Riyadh)
│   │   ├── جدة (Jeddah)
│   │   └── ...
│   ├── 🇪🇬 Egypt
│   └── ... (22 Arab countries)
├── أوروبا (Europe)
├── أمريكا الشمالية (North America)
├── آسيا (Asia)
├── أفريقيا (Africa)
└── أوقيانوسيا (Oceania)
```

---

## 🔧 Backend API

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/rooms` | GET | List active rooms |
| `/api/register` | POST | Register new user |
| `/api/login` | POST | Member login |

### Socket.IO Events

| Event | Direction | Description |
|-------|-----------|-------------|
| `joinRoom` | Client → Server | Join a chat room |
| `leaveRoom` | Client → Server | Leave a room |
| `message` | Bidirectional | Send/receive message |
| `pm` | Bidirectional | Private message |
| `typing` | Client → Server | Typing indicator |
| `userJoin` | Server → Client | User joined notification |
| `userLeave` | Server → Client | User left notification |
| `roomUsers` | Server → Client | Updated user list |
| `roomHistory` | Server → Client | Last 50 messages |

---

## 📄 License

MIT © DARDESH Team 2026
