# HeyChat Backend Service

A high-performance, real-time messaging backend built with **Spring Boot 3 (Java 21)**, **Spring WebSocket**, **Apache Kafka**, and **Cloudflare R2 / AWS S3**. 

Designed as a backend for mobile clients (e.g., Flutter with SQLite local storage), it provides instant WebSocket messaging, ticket-based WebSocket authentication, OTP email verification, and secure cloud storage.

---

## 🚀 Features

- **Real-Time WebSocket Engine**: Instant bi-directional messaging over WebSockets (`/ws-chat`) supporting:
  - `CHAT` messages (sent, delivered, read tracking)
  - `EDIT` & `DELETE_EVERYONE` message events
  - `READ` status updates
  - `USER_STATUS` (Real-time online/offline presence broadcasts)
  - `ONLINE_USERS_LIST` on connection establishing
- **Secure Ticket-Based WebSocket Auth**: One-time tickets generated via HTTP REST endpoints (`/api/ws-ticket`) to establish secure WebSocket sessions without exposing long-lived JWT tokens in URL parameters.
- **Authentication & Email OTP**:
  - JWT (JSON Web Tokens) for API authorization
  - Email OTP generation and verification via Brevo / SMTP
- **Cloud Media Uploads**: Integrated with Cloudflare R2 (S3-compatible) for profile picture and chat media uploads.
- **Event Streaming Infrastructure**: Docker Compose setup featuring Apache Kafka (KRaft mode) and Kafka UI for monitoring.
- **Client Local Storage Friendly**: Decoupled real-time message routing layer optimized for mobile clients maintaining local SQLite databases.

---

## 🛠️ Tech Stack

- **Language & Runtime**: Java 21
- **Framework**: Spring Boot 3.3.4 (Spring Web, Spring Security, Spring WebSocket)
- **Database**: SQLite / PostgreSQL (Spring Data JPA / Hibernate)
- **Message Broker**: Apache Kafka (KRaft Mode)
- **Cloud Storage**: Cloudflare R2 / AWS S3 (AWS SDK v2)
- **Security & Tokens**: JJWT 0.12.6, Spring Security, Signed OTP Tokens
- **Environment Management**: `spring-dotenv` (`.env`)

---

## 📂 Project Structure

```
chatApp_App/
├── docker-compose.yml         # Apache Kafka & Kafka UI services
├── pom.xml                    # Maven dependencies and build setup
├── .env                       # Environment configuration
└── src/
    └── main/
        ├── java/com/app/chatApp/
        │   ├── config/        # Security, WebSocket, R2/S3, and UserDetails configs
        │   ├── controller/    # REST Endpoints (Auth, User, Ticket, ImageUpload)
        │   ├── dto/           # Data Transfer Objects
        │   ├── exception/     # Global Exception Handler
        │   ├── handlers/      # WebSocket Text Handler (ChatHandler)
        │   ├── kafka/         # Kafka Consumers & Topics config
        │   ├── repository/    # JPA Repositories
        │   ├── security/      # JWT Filter, JWT Utility, and OTP Token Utility
        │   ├── service/       # Business Logic (Auth, User, Email, Ticket)
        │   └── vo/            # Entity Value Objects
        └── resources/
            └── application.yaml # Application configuration
```

---

## ⚙️ Environment Configuration

Create or update the `.env` file in the root directory:

```env
ALLOWED_CORS_ORIGINS=http://localhost:5173,http://localhost:4000,*
CHAT_SECRET=your_chat_secret_here

DATASOURCE_DRIVER_CLASSNAME=org.sqlite.JDBC
DATASOURCE_URL=jdbc:sqlite:chatapp.db
DATASOURCE_USERNAME=sa
DATASOURCE_PASS=

JPA_HIBERNATE_DDL_AUTO=update
JPA_HIBERNATE_DIALECT=org.hibernate.community.dialect.SQLiteDialect
JPA_HIBERNATE_GENERATE_DDL=true
JPA_HIBERNATE_SHOW_SQL=false

EMAIL_FROM_USERNAME=your-email@example.com
EMAIL_HOST=smtp-relay.brevo.com
EMAIL_PASSWORD=your_smtp_password
EMAIL_PORT=587
EMAIL_USERNAME=your_smtp_username

JWT_SECRET=your_jwt_secret_key_here
KAFKA_SERVER_URL=localhost:9092
MSG_ENCRYPTION_SECRET=your_encryption_secret_here

CLOUDFLARE_R2_ACCOUNT_ID=your_account_id
CLOUDFLARE_R2_ACCESS_KEY=your_access_key
CLOUDFLARE_R2_SECRET_KEY=your_secret_key
CLOUDFLARE_R2_BUCKET_NAME=your_bucket_name
CLOUDFLARE_R2_PUBLIC_DOMAIN=http://localhost
```

---

## 🚦 Getting Started

### 1. Start Prerequisites (Kafka & Kafka UI)

Start Kafka and Kafka UI using Docker Compose:

```bash
docker compose up -d
```

- **Kafka Broker**: `localhost:9092`
- **Kafka UI**: [http://localhost:8085](http://localhost:8085)

### 2. Build the Application

Build the Spring Boot application using Maven:

```bash
mvn clean compile
```

### 3. Run the Application

Run the application locally:

```bash
mvn spring-boot:run
```

The server will start on port `8080`.

---

## 📡 API & WebSocket Endpoints

### REST Endpoints

| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `POST` | `/auth/signup` | Register a new user | ❌ No |
| `POST` | `/auth/login` | Authenticate and obtain JWT token | ❌ No |
| `POST` | `/auth/verify-otp` | Verify email OTP code | ❌ No |
| `POST` | `/auth/resend-otp` | Resend verification OTP code | ❌ No |
| `POST` | `/api/ws-ticket` | Generate a one-time WebSocket connection ticket |  Yes (JWT) |
| `GET` | `/users/me` | Fetch current user profile |  Yes (JWT) |
| `GET` | `/users/all` | Fetch all registered users |  Yes (JWT) |
| `POST` | `/users/update-profile-pic` | Update user profile picture URL |  Yes (JWT) |
| `POST` | `/upload/image` | Upload an image file to Cloudflare R2 |  Yes (JWT) |

### WebSocket Endpoint

- **URL**: `ws://localhost:8080/ws-chat?ticket={ONE_TIME_TICKET}`
- **Protocol**: Text WebSocket JSON messages

#### Sample Message Payload (`CHAT`)
```json
{
  "msgId": "uuid-1234",
  "sender": "1234567890",
  "receiver": "0987654321",
  "message": "Hello World!",
  "type": "CHAT",
  "timeStamp": 1728000000000
}
```

---

## 🧪 Running Tests

To run the unit and context loading tests:

```bash
mvn test
```
