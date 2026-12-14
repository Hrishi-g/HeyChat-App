# HeyChat

A full-stack, real-time messaging application combining a **Flutter** mobile client (`frontend/`) and a **Spring Boot 3 (Java 21)** backend (`backend/`).

---

## Repository Structure

```text
HeyChat/
├── frontend/   # Flutter mobile app (Android / iOS)
└── backend/    # Spring Boot 3 real-time messaging & auth server
```

---

## Features

### Mobile App (`frontend/`)
- **Real-Time Messaging**: Instant bi-directional chat over WebSockets (`web_socket_channel`).
- **Encrypted Local Storage**: Uses `sqflite_sqlcipher` and `flutter_secure_storage` for local message & token storage.
- **Authentication**: Email OTP, JWT auth, and Google Sign-In (`google_sign_in`).
- **APK Releases**: Downloadable Android APK available via GitHub **Releases**.

### Backend Server (`backend/`)
- **WebSocket Engine**: Real-time `CHAT`, `EDIT`, `DELETE_EVERYONE`, `READ`, and `USER_STATUS` events over `/ws-chat`.
- **Ticket-Based WebSocket Auth**: One-time tickets via `/api/ws-ticket` so long-lived JWTs are never exposed in WebSocket URLs.
- **Auth & OTP**: JWT authorization + email OTP verification.
- **Database & Streaming**: SQLite / PostgreSQL (Spring Data JPA) and Apache Kafka (KRaft mode via `docker-compose.yml`).
- **Cloud Media Storage**: Cloudflare R2 / AWS S3 integration for profile & chat media.

---

## Download & Install APK

1. Open the **Releases** page on GitHub.
2. Download the latest `.apk` file.
3. Open it on your Android device and allow installation from unknown sources if prompted.

---

## Getting Started (Local Development)

### 1. Start the Backend (`backend/`)
See [backend/README.md](backend/README.md) for full configuration details.

```bash
cd backend
# Start Kafka (optional, if using Kafka services)
docker compose up -d

# Run Spring Boot server (Java 21 + Maven)
./mvnw spring-boot:run
```

### 2. Run the Flutter App (`frontend/`)
See [frontend/README.md](frontend/README.md) for environment setup (`.env` / `adb reverse`) details.

```bash
cd frontend
flutter pub get
flutter run --dart-define-from-file=.env
```

To build a release APK locally:
```bash
cd frontend
flutter build apk --release
```
