# Meridian Flight Management System

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Angular](https://img.shields.io/badge/Angular-21.2-red.svg)](https://angular.dev/)
[![Java](https://img.shields.io/badge/Java-21-blue.svg)](https://www.oracle.com/java/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-blue.svg)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-Cache%20%26%20Lock-red.svg)](https://redis.io/)
[![License](https://img.shields.io/badge/License-Proprietary-yellow.svg)]()

> **Meridian** is an enterprise-grade airline reservation and flight operations management platform engineered with modern full-stack technologies. It provides seamless booking flows, real-time distributed seat locking with Redis and Lua scripting, automated fare computation and coupon validation, payment processing via Razorpay (with presentation demo mode), and an integrated AI support chatbot powered by Spring AI and Ollama.

---

## 1. System Architecture

Meridian follows a multi-tier, decoupled architecture designed for high throughput, transactional consistency, and data security:

```mermaid
graph TD
    subgraph Client ["Frontend Client (Angular 21)"]
        UI[User Interface / SSR / SCSS]
        AuthGuard[Guards & Interceptors]
        ChatWidget[AI Chatbot Widget]
    end

    subgraph Gateway_Security ["Security & API Layer"]
        SecurityConfig[Spring Security 6 + CORS Filter]
        JWT[Stateless JWT Access Tokens / 15-min TTL]
        RefreshService[PostgreSQL Hashed Refresh Tokens & Rotation]
    end

    subgraph Services ["Application Services (Spring Boot 3)"]
        FlightService[Flight & Schedule Service]
        SeatLockService[Atomic Distributed Seat Lock Engine]
        FareService[Dynamic Pricing & Coupon Engine]
        BookingService[Booking & Passenger Orchestrator]
        PaymentService[Razorpay Gateway & Demo Mode Handler]
        CancellationService[Cancellation & Refund Workflow]
        AIService[Spring AI Chatbot Service]
    end

    subgraph Data ["Persistence & Cache"]
        Postgres[(PostgreSQL 17 Database)]
        Redis[(Redis Cache & Distributed Locks)]
        OllamaEngine[Local Ollama LLM / Qwen / LLaMA]
    end

    UI -->|HTTP / REST| SecurityConfig
    AuthGuard -->|Bearer Token / HttpOnly Cookie| JWT
    ChatWidget -->|Domain Queries & Dynamic Tool Calls| AIService
    SecurityConfig --> Gateway_Security
    Gateway_Security --> Services
    SeatLockService -->|Atomic Lua Lock Acquisition & TTL| Redis
    FareService -->|Cached Air/Airport Lookups| Redis
    Services -->|Hibernate JPA 6| Postgres
    RefreshService -->|SHA-256 Hashed Tokens| Postgres
    AIService -->|Dynamic Function Calling / Tools| OllamaEngine
```

---

## 2. Core Features

### 🛫 Flight Management & Search
- Full interactive search by trip type (One-way / Round-trip), origin/destination airport code or city name, departure date, and airline.
- Real-time schedule monitoring, seat availability calculations, and duration/stops breakdown.

### 🔒 Atomic Distributed Seat Locking
- Real-time seat hold mechanism powered by **Redis distributed keys** and **atomic Lua scripts**.
- Prevents double-booking race conditions across concurrent sessions under high traffic.
- Automatic TTL expiration (default 3 minutes) with synchronized PostgreSQL transaction release.

### 💳 Payment Processing & Demo Mode
- Integrated with **Razorpay Payment Gateway** for test and production transactions with signature verification.
- Built-in **Presentation Demo Mode** (`payment.demo-mode=true`) enabling fluid end-to-end demonstrations without external webhook delays or test popups.

### 🎫 Booking, Cancellation & Automated Refunds
- Complete booking life-cycle: `PENDING` &rarr; `CONFIRMED` &rarr; `CANCELLED`.
- Automated cancellation fee calculation (10% standard cancellation fee) and refund amount credit.
- Immediate seat lock release upon trip cancellation.

### 🤖 AI Support Chatbot (Spring AI + Ollama)
- Interactive chatbot widget integrated into the UI.
- Dual-mode intelligence:
  - **Static FAQs:** Markdown-guided workflows for booking, payment, cancellation, and seat policies.
  - **Dynamic Tool Calling:** Live database lookups for flight availability, flight schedules, and coupon verification.

### 🔐 Enterprise Security & Auth Architecture
- Stateless JWT access tokens (15-minute expiration) paired with HttpOnly refresh cookies.
- Cryptographic SHA-256 token hashing in PostgreSQL with **Refresh Token Family Rotation** and **Reuse Attack Detection**.
- Role-based authorization (`USER`, `ADMIN`) with Spring Method Security (`@PreAuthorize`).
- Strict ownership verification against Insecure Direct Object References (IDOR).

---

## 3. Technology Stack

| Layer | Technologies |
|---|---|
| **Frontend** | Angular 21, TypeScript, RxJS, SCSS, Vitest |
| **Backend** | Java 21, Spring Boot 3.4.3, Spring Security 6, Spring Data JPA, Spring AI |
| **Database** | PostgreSQL 17 (Default schema: `flight_booking_system`) |
| **Caching & Locking** | Redis (Distributed cache & Lua lock scripts) |
| **Payment Gateway** | Razorpay SDK |
| **AI / LLM** | Ollama (`qwen3:1.7b` / `llama3.2:1b`) |
| **Build & Tooling** | Maven Wrapper (`mvnw`), npm |

---

## 4. Repository Structure

```text
ModdY_Project/
├── .gitignore                          # Root ignore configuration
├── README.md                           # Master documentation
├── flight-frontend/                    # Angular 21 Frontend Application
│   ├── .env.example                    # Frontend environment configuration template
│   ├── package.json                    # Node dependencies & build scripts
│   ├── angular.json                    # Angular CLI workspace configuration
│   ├── src/
│   │   ├── app/                        # Components, services, guards, models
│   │   │   ├── core/                   # Auth, interceptors, models, directives
│   │   │   ├── features/               # Admin, Auth, Booking, Flights, Home, Profile
│   │   │   └── shared/                 # Navbar, Footer, Chatbot widget
│   │   └── environments/               # Target environments (apiUrl, client keys)
│   └── public/                         # Static assets and logo
└── flight_backend/                     # Spring Boot 3 Backend Application
    ├── .env.example                    # Backend environment variable template
    ├── pom.xml                         # Maven dependencies and build definition
    ├── docs/
    │   └── ENVIRONMENT_SETUP.md        # Environment parameter reference
    ├── load-tests/                     # k6 / JavaScript load test scripts
    └── src/
        ├── main/java/com/example/flight/ # Application source code
        └── test/java/com/example/flight/ # JUnit 5 / Mockito test suites
```

---

## 5. Environment Configuration

### Backend Configuration (`flight_backend`)
Copy `flight_backend/.env.example` to `flight_backend/.env` (or supply system environment variables):

```bash
cp flight_backend/.env.example flight_backend/.env
```

Key environment properties:

| Key | Description | Example / Recommended |
|---|---|---|
| `spring.datasource.url` | PostgreSQL JDBC connection string | `jdbc:postgresql://localhost:5432/Flight` |
| `spring.datasource.username` | Database user | `postgres` |
| `spring.datasource.password` | Database password | `<your-db-password>` |
| `server.port` | Backend HTTP port | `8081` |
| `jwt.secret` | 256-bit secret key (HS256) | Generate with `openssl rand -hex 32` |
| `jwt.access.expiration` | Access token lifetime in ms | `900000` (15 min) |
| `jwt.refresh.expiration` | Refresh token lifetime in ms | `604800000` (7 days) |
| `spring.mail.username` | SMTP email account | `<your-email@gmail.com>` |
| `spring.mail.password` | SMTP App password | `<16-char-gmail-app-password>` |
| `google.client.id` | Google OAuth2 Client ID | `<client-id>.apps.googleusercontent.com` |
| `google.client.secret` | Google OAuth2 Client Secret | `<client-secret>` |
| `cors.allowed-origins` | Permitted frontend origins | `http://localhost:4200` |
| `spring.data.redis.host` | Redis host | `localhost` |
| `spring.data.redis.port` | Redis port | `6379` |
| `SEAT_LOCK_DURATION_MINUTES` | Redis seat hold duration | `3` |
| `razorpay.key.id` | Razorpay API key ID | `<rzp_test_your_id>` |
| `razorpay.key.secret` | Razorpay API secret key | `<razorpay_secret>` |
| `payment.demo-mode` | Instant demo payment verification | `true` or `false` |
| `spring.ai.ollama.base-url` | Local Ollama API host | `http://localhost:11434` |
| `spring.ai.ollama.chat.options.model` | Chatbot LLM model name | `qwen3:1.7b` |

### Frontend Configuration (`flight-frontend`)
Copy `flight-frontend/.env.example` as a template and configure `flight-frontend/src/environments/environment.ts`:

```typescript
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8081',
  razorpayKeyId: 'YOUR_RAZORPAY_KEY_ID',
  googleClientId: 'YOUR_GOOGLE_CLIENT_ID.apps.googleusercontent.com'
};
```

---

## 6. Setup & Installation

### Prerequisites
- **JDK 21** or later
- **Node.js 20+** and **npm 10+**
- **PostgreSQL 17** (with a database named `Flight`)
- **Redis 7+** (running locally on port `6379`)
- *(Optional)* **Ollama** running locally on port `11434` with model `qwen3:1.7b` pulled (`ollama pull qwen3:1.7b`)

### 1. Database Initialization
Ensure PostgreSQL is running and create the database:
```sql
CREATE DATABASE "Flight";
```
Hibernate will automatically create and update the schema `flight_booking_system` based on entity definitions.

### 2. Backend Setup
Navigate to `flight_backend`:
```bash
cd flight_backend
./mvnw clean install -DskipTests
./mvnw spring-boot:run
```
The backend API server will start on `http://localhost:8081`.

### 3. Frontend Setup
Navigate to `flight-frontend`:
```bash
cd flight-frontend
npm install
npm start
```
The application will launch on `http://localhost:4200`.

---

## 7. Testing & Quality Verification

### Run Backend Tests
Meridian includes comprehensive integration and unit tests covering security, token rotation, Redis concurrency, pricing rules, payment handling, and chatbot tool execution:

```bash
cd flight_backend
./mvnw test
```

To run individual test suites:
```bash
# Security & Token Rotation Tests
./mvnw test -Dtest=SecurityMigrationVerificationTest

# Phase 1 Authentication & Method Security
./mvnw test -Dtest=Phase1SecurityVerificationTest

# Phase 2 Distributed Redis Seat Locking (Lua scripts, concurrency, TTL)
./mvnw test -Dtest=Phase2RedisSeatLockTest

# Chatbot FAQ & Dynamic Function Calling Tests
./mvnw test -Dtest=ChatbotStaticAndDynamicTest
```

### Run Frontend Tests
```bash
cd flight-frontend
npm test
```

### Production Build Verification
To compile production-ready bundles:
```bash
# Frontend production build
cd flight-frontend
npm run build

# Backend production package
cd flight_backend
./mvnw clean package -DskipTests
```

---

## 8. Forking & Contributing Instructions

1. **Fork the Repository:** Click the **Fork** button at the top right of the GitHub repository page.
2. **Clone your Fork:**
   ```bash
   git clone https://github.com/<your-username>/Flight-management-system.git
   cd Flight-management-system
   ```
3. **Set Up Remote Upstream:**
   ```bash
   git remote add upstream https://github.com/SpoorthiGTalanki/Flight-management-system.git
   ```
4. **Create a Feature Branch:**
   ```bash
   git checkout -b feature/your-feature-name
   ```
5. **Develop and Test:**
   - Follow standard coding guidelines.
   - Run `./mvnw test` and `npm test` before committing.
   - **Never commit real credentials or `.env` files.**
6. **Commit and Push:**
   ```bash
   git commit -m "feat: description of changes"
   git push origin feature/your-feature-name
   ```
7. **Open a Pull Request:** Open a PR against the `main` branch of upstream with a comprehensive summary of modifications.

---

## 9. Deployment Guidelines

### Containerized / Production Deployment
1. **Database:** Deploy PostgreSQL with persistent volume storage and configure connection pooling via HikariCP.
2. **Cache:** Deploy a managed Redis cluster or Redis container with password authentication (`spring.data.redis.password`).
3. **Environment Secrets:** Supply all secrets via Kubernetes Secrets, AWS Secrets Manager, or container environment variables. Never bake secrets into container images.
4. **Frontend:** Serve the compiled Angular output (`flight-frontend/dist/flight-frontend/browser`) via Nginx, Cloudflare Pages, or AWS S3 + CloudFront with HTTPS enabled.
5. **Reverse Proxy:** Configure Nginx or an Ingress Controller with SSL/TLS termination, rate limiting, and appropriate CORS headers pointing to `server.port=8081`.
