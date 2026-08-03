# DifabelZone

> Inclusive E-Commerce & Donation Crowdfunding Platform for People with Disabilities

DifabelZone is a full-featured e-commerce REST API built with Spring Boot 3.4 + Java 17, designed to support Disability-Owned Business (DOB) verification, accessibility-aware product discovery, donation wishlists, and secure JWT-based authentication.

- **API Base URL (local):** `http://localhost:8088/api/v1`
- **Swagger UI:** `http://localhost:8088/api/v1/swagger-ui/index.html`
- **OpenAPI Spec:** `http://localhost:8088/api/v1/api-docs`
- **Export (JSON):** `http://localhost:8088/api/v1/public/api-docs/export.json`

---

## Table of Contents

- [Features](#features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Entity Relationship](#entity-relationship)
- [Prerequisites](#prerequisites)
- [Quick Start (H2 In-Memory)](#quick-start-h2-in-memory)
- [Docker Setup (Production-Like)](#docker-setup-production-like)
- [Configuration Reference](#configuration-reference)
- [API Documentation](#api-documentation)
- [Project Structure](#project-structure)
- [API Endpoints](#api-endpoints)
- [Authentication Flow](#authentication-flow)
- [Testing](#testing)
- [Contributing](#contributing)

---

## Features

### E-Commerce
- Product catalog with categories, search, and pagination
- Shopping cart management (add, update, remove items)
- Order placement with payment method selection
- Order status tracking with full status history
- Flash sales with time-limited discounts
- Product reviews and ratings
- Wishlist management
- Coupon/discount system
- Product image management

### Disability-Owned Business (DOB) Badge
- Users can request DOB badge verification
- Admin approves/rejects badge requests
- Products display seller DOB status (badge, disability description, verification date)
- Filter and highlight disability-owned businesses

### Donation Crowdfunding
- Beneficiaries create donation wishlists with target amounts
- Public users can donate to wishlists
- Auto-funded status when collected amount reaches target
- Email notifications for donation confirmations
- SendGrid integration for transactional emails

### Accessibility
- Global exception handler with consistent error response format
- Rate limiting (120 req/min general, 10 req/min auth)
- Optional CAPTCHA verification on login
- Configurable CORS and security headers (CSP, XSS, HSTS)
- Prometheus metrics for monitoring

### Security
- JWT-based authentication (access + refresh tokens)
- HttpOnly secure cookies + Bearer header support
- Role-based authorization (USER, SELLER, ADMIN)
- Token blacklisting for logout
- Brute-force protection with failed login tracking
- Redis-backed token blacklist (optional, falls back to in-memory)

---

## Technology Stack

| Layer | Technology |
|-------|-----------|
| **Language** | Java 17 (Temurin) |
| **Framework** | Spring Boot 3.4.1 |
| **Security** | Spring Security 6 + JJWT 0.12.6 |
| **Database** | PostgreSQL 16 (prod), H2 (dev/test) |
| **Migrations** | Flyway 10.x |
| **ORM** | Hibernate 6.x + JPA |
| **Cache** | Redis 7 (via Spring Data Redis) |
| **API Docs** | SpringDoc OpenAPI 2.8.0 (Swagger UI) |
| **Email** | SendGrid (SendGrid Java SDK) |
| **Maps** | ModelMapper 3.2.6 + record module |
| **Build** | Maven 3.x |
| **Container** | Docker + Docker Compose |
| **CI** | GitHub Actions |
| **Monitoring** | Spring Actuator + Prometheus |

---

## Architecture

> Diagram di bawah dibuat dengan **Mermaid.js** (di-render langsung oleh GitHub). Garis putus-putus = komponen **planned** (belum ada di kode).

### 1. Arsitektur & Alur Request (Overview)

```mermaid
flowchart TB
    classDef planned fill:#fff3cd,stroke:#d97706,stroke-dasharray: 4 4
    classDef store fill:#e8f5e9,stroke:#2e7d32
    classDef ext fill:#ede7f6,stroke:#5e35b1

    CLI["Client · Web / Mobile Frontend"]

    subgraph EXT["External Services"]
        MID["Midtrans Payment Gateway<br/>POST snap/v1/transactions · GET /v2/{orderId}/status"]:::ext
        SG["SendGrid · Email & OTP"]:::ext
        RECAP["Google reCAPTCHA"]:::ext
    end

    subgraph APP["Spring Boot Application · context-path /api/v1"]
        subgraph FIL["Security Filter Chain"]
            F1["CORS"]
            F2["AuthTokenFilter · JWT validate + blacklist check"]
            F3["RateLimitInterceptor · in-memory per-IP"]
            F4["Exception Translation"]
        end

        subgraph CTRL["Controller Layer"]
            C_AUTH["AuthController / EmailVerificationController"]
            C_ORDER["OrderController"]
            C_PAY["PaymentController"]
            C_PROOF["PaymentProofController"]
            C_DON["DonationWishlistController"]
        end

        subgraph SVC["Service Layer · Business Logic"]
            S_OTP["OtpVerificationServiceImpl"]
            S_ORDER["OrderServiceImpl · placeOrder"]
            S_MID["MidtransServiceImpl<br/>chargeOrder / chargeDonation / handleNotification / reconcile"]
            S_API["MidtransApiClient · RestClient + verifySignature (SHA-512)"]
            S_PROOF["PaymentProofServiceImpl · approve / reject"]
            S_DON["DonationWishlistServiceImpl · confirmDonation"]
        end

        REPO["Repositories · Spring Data JPA"]

        IDEMP["Idempotency Key via Redis"]:::planned
        STRAT["Payment Strategy (PaymentIntent / CheckoutSession)"]:::planned
    end

    subgraph DATA["Data & Caching Layer"]
        PG[("PostgreSQL · orders · payments · payment_proofs · donations · donation_wishlists")]:::store
        RD[("Redis · OTP store · JWT blacklist · cache (categories / productById)")]:::store
    end

    CLI -->|"1 · HTTP request (JWT cookie)"| FIL
    F1 --> F2 --> F3 --> F4
    F4 -->|"2 · Dispatch /api/v1/*"| CTRL

    C_AUTH --> S_OTP
    C_ORDER --> S_ORDER
    C_PAY --> S_MID
    C_PROOF --> S_PROOF
    C_DON --> S_DON

    C_PAY -.->|"3 · Check Idempotency Key (planned)"| IDEMP
    IDEMP -.->|"GET + EXPIRE"| RD
    C_PAY -.->|"Strategy dispatch (planned)"| STRAT
    STRAT -.-> S_MID

    S_ORDER -->|"4 · validate stock/coupon · create order + payment PENDING"| REPO
    S_MID -->|"5 · Process ke Payment Gateway"| S_API
    S_API -->|"POST snap/v1/transactions"| MID
    MID -->|"snapToken + redirectUrl"| S_API
    S_MID -->|"6 · Simpan ke Database (pgStatus=PENDING)"| REPO
    REPO --> PG

    MID -->|"7 · Webhook → POST /public/payments/midtrans/notification"| C_PAY
    C_PAY -->|"8 · verifySignature SHA-512"| S_MID
    S_MID -->|"9 · applyStatus → ORDER_ACCEPTED / CANCELLED"| REPO
    S_MID -->|"10 · Poll GET /v2/{id}/status · Reconcile job 10 min"| MID

    S_PROOF -->|"11 · approve proof → ORDER_ACCEPTED"| REPO
    S_DON -->|"12 · confirmDonation → collectedAmount / FUNDED"| REPO
    S_OTP -->|"saveOtp / verifyOtp"| RD
    F2 -->|"token blacklist lookup"| RD
    S_ORDER -->|"@Cacheable hit/miss"| RD
    S_OTP --> SG
    C_AUTH --> RECAP
```

### 2. Payment Intent Flow (Order & Donation via Midtrans Snap)

```mermaid
sequenceDiagram
    autonumber
    participant F as Client / Frontend
    participant C as PaymentController
    participant M as MidtransServiceImpl
    participant A as MidtransApiClient
    participant G as Midtrans Gateway
    participant R as Redis
    participant P as PostgreSQL

    F->>C: POST /users/orders/{orderId}/midtrans/charge (JWT)
    Note over C,M: X-Idempotency-Key check (planned, via Redis)
    C->>M: chargeOrder(email, orderId)
    M->>A: createSnapTransaction(transaction_details)
    A->>G: POST snap/v1/transactions
    G-->>A: snapToken + redirectUrl
    A-->>M: MidtransChargeResponse
    M->>P: save pgSnapToken/pgRedirectUrl · pgStatus=PENDING
    M-->>C: MidtransChargeResponse
    C-->>F: snapToken + redirectUrl
    F->>G: open Midtrans Snap · user pays off-site
    Note over M,G: Path sama untuk Donation:<br/>POST /users/donations/{donationId}/midtrans/charge<br/>order_id = DON-{donationId}
```

### 3. Webhook / Session Flow (Konfirmasi Status Pembayaran)

```mermaid
sequenceDiagram
    autonumber
    participant G as Midtrans Gateway
    participant C as PaymentController
    participant M as MidtransServiceImpl
    participant A as MidtransApiClient
    participant P as PostgreSQL

    G->>C: POST /public/payments/midtrans/notification (order_id, status_code, gross_amount, signature_key)
    C->>M: handleNotification(payload)
    M->>A: verifySignature() → SHA-512(serverKey + orderId + statusCode + grossAmount)
    A-->>M: valid (constant-time compare)
    alt order_id diawali "DON-"
        M->>P: applyDonationStatus → confirmDonation<br/>(collectedAmount += amount · status FUNDED jika target tercapai)
    else order produk
        M->>P: applyStatus → capture/settlement = ORDER_ACCEPTED<br/>deny/cancel/expire/failure = CANCELLED
    end
    M->>P: OrderStatusHistory · audit trail
    M-->>C: 200 OK
    Note over M: Safety net: MidtransReconciliationJob (polling tiap 10 menit)<br/>+ admin POST /admin/payments/reconcile jika webhook terlewat
```

Request flow: Client → Spring Security filter chain (CORS → JWT → rate limiting in-memory → exception translation) → context path `/api/v1` → Controllers → Services → Repositories, dengan integrasi eksternal (Midtrans, SendGrid, reCAPTCHA) dan datastore sesuai profile aktif.

> Sumber diagram layer umum: `docs/diagrams/architecture.excalidraw` (bisa diedit ulang di [Excalidraw](https://excalidraw.com/)). Diagram alur di atas memakai Mermaid inline (sumber = file ini sendiri).

### Layer Description

| Layer | Responsibility |
|-------|---------------|
| **Controllers** | HTTP request handling, validation, response formatting (27 controllers) |
| **Services** | Business logic, transaction management, external service calls (`MidtransServiceImpl`, `OtpVerificationServiceImpl`, dst.) |
| **Repositories** | Database access via Spring Data JPA (28 repositories) |
| **Config** | Security, caching, WebSocket, CORs, rate limiting, OpenAPI |
| **DTOs** | Request/response data transfer objects with `@Schema` annotations (35+ DTOs) |
| **Entities** | JPA entity classes mapped to PostgreSQL tables (28 entities + 3 join tables) |

Catatan arsitektur (sesuai kode saat ini):

- **Payment gateway = Midtrans saja** (Snap). Tidak ada pola Strategy; semua alur payment lewat satu implementasi `MidtransServiceImpl` + `MidtransApiClient`.
- **Idempotency key belum ada** — `Order` memakai `@Version` optimistic-lock sebagai pengaman konflik update saja. Idempotency di-diagram sebagai *planned*.
- **Redis aktif hanya di profile `docker`** untuk OTP store, OTP rate limiter, JWT token blacklist, dan Spring Cache (`categories`, `productById`). Di profile `h2`/`dev` diganti implementasi in-memory.
- **Rate limiting HTTP berbasis in-memory** (`ConcurrentHashMap` per-IP di `RateLimitInterceptor`), bukan Redis.
- Tanpa `MIDTRANS_SERVER_KEY`, seluruh alur berjalan dalam **dev-mock mode** (snap token palsu, tetap menyimpan state `PENDING`).
- Webhook diverifikasi dengan **SHA-512** atas `serverKey + orderId + statusCode + grossAmount` (constant-time compare).

---

## Entity Relationship

<img src="docs/diagrams/er-diagram.svg" alt="DifabelZone ERD" />

Skema fisik lengkap (28 tabel + 3 join table). **PK** = primary key, **FK** = foreign key, **UQ** = unique.

> Sumber diagram: `docs/diagrams/er-diagram.excalidraw` (bisa diedit ulang di [Excalidraw](https://excalidraw.com/)).

Catatan:

- `orders` **tidak punya FK ke `users`** — order terhubung ke pemiliknya lewat kolom `email` (garis putus-putus).
- `orders.coupon_code` mengacu `coupons.code` berdasarkan nilai, bukan FK (garis putus-putus).
- `product_accessibility_attributes`, `wishlist_items`, dan `user_role` adalah join table relasi many-to-many.
- `payments` berelasi `1 : 1` dengan `orders` (FK `orders.payment_id`).
- `orders` terhubung ke `payments` dan `payment_proofs` masing-masing `1 : 1`.

---

## Prerequisites

- **Java 17+** (Temurin/OpenJDK)
- **Maven 3.9+** (or use bundled `./mvnw`)
- **Docker 24+ & Docker Compose v2** (for production-like setup)
- **Node.js** (optional, for Insomnia API collection import)

---

## Quick Start (H2 In-Memory)

The fastest way to run DifabelZone — uses H2 in-memory database, no Docker required.

```bash
# Clone
git clone https://github.com/hendwunga/DifabelZone.git
cd DifabelZone/backend

# Build & test
./mvnw clean test

# Run
./mvnw spring-boot:run

# Or build and run the JAR
./mvnw clean package -DskipTests
java -jar target/backend-0.0.1-SNAPSHOT.jar
```

The app starts at `http://localhost:8088/api/v1`. Active profile: `h2` (default).

### Default Accounts (seeded by DataInitializer)

| Username | Password | Role |
|----------|----------|------|
| `admin` | `adminPass` | ADMIN |
| `seller1` | `sellerPass` | SELLER (has DOB badge) |
| `user1` | `userPass` | USER |

### H2 Console

Access: `http://localhost:8088/api/v1/h2-console`
- JDBC URL: `jdbc:h2:mem:difabelzone`
- Username: `sa`
- Password: *(empty)*

---

## Docker Setup (Production-Like)

Runs PostgreSQL 16 + Redis 7 + Backend in containers.

```bash
cd DifabelZone

# Create .env (customize passwords)
cp .env.example .env
# Edit .env: set DB_PASSWORD and JWT_SECRET (min 32 chars)

# Build JAR locally
cd backend && ./mvnw clean package -DskipTests && cd ..

# Build Docker image
cp backend/target/backend-0.0.1-SNAPSHOT.jar /tmp/difabelzone-build/app.jar
docker build -t difabelzone-backend:local /tmp/difabelzone-build/

# Start all services
docker compose -f docker-compose.local.yml up -d

# Check logs
docker compose -f docker-compose.local.yml logs -f backend
```

### Docker Compose Files

| File | Purpose |
|------|---------|
| `docker-compose.local.yml` | Local dev with PostgreSQL + Redis + pre-built JAR |
| `docker-compose.dev.yml` | Dev with hot-reload (`develop.watch`) |

---

## Configuration Reference

### Active Profiles

| Profile | Database | Cache | Use Case |
|---------|----------|-------|----------|
| `h2` (default) | H2 in-memory | Simple | Local development, testing |
| `dev` | PostgreSQL (local) | Simple | Local with real DB |
| `docker` | PostgreSQL (container) | Redis | Production-like Docker setup |

### Environment Variables

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `DB_PASSWORD` | Yes (docker) | — | PostgreSQL password |
| `JWT_SECRET` | Yes | — | Base64-encoded JWT signing key (min 256-bit) |
| `DB_URL` | No | `jdbc:postgresql://db:5432/difabelzone` | PostgreSQL JDBC URL |
| `DB_USERNAME` | No | `difabelzone` | PostgreSQL username |
| `REDIS_HOST` | No | `redis` | Redis hostname |
| `REDIS_PORT` | No | `6379` | Redis port |
| `RECAPTCHA_SECRET_KEY` | No | *(empty)* | Google reCAPTCHA secret (disabled if empty) |
| `SENDGRID_API_KEY` | No | *(empty)* | SendGrid API key (email disabled if empty) |
| `IMAGE_BASE_URL` | No | `http://localhost:8088/images` | Base URL for product images |
| `FRONTEND_URL` | No | `http://localhost:5173/` | CORS allowed origin |

### Generate JWT Secret

```bash
openssl rand -base64 64
```

### Seed Data

`DataInitializer` runs on startup and creates:

- **Roles:** `ROLE_USER`, `ROLE_SELLER`, `ROLE_ADMIN`
- **Users:** admin, seller1 (with DOB badge), user1
- **Categories:** Electronics, Fashion, Home & Living, Health & Beauty, Sports
- **Products:** 10 products across categories (seller1 is the seller)
- **Flash Sales:** 2 active flash sales

---

## API Documentation

### Swagger UI

Once running, visit:

```
http://localhost:8088/api/v1/swagger-ui/index.html
```

The Swagger UI provides interactive API exploration with:

- All 27 controllers documented with `@Tag` and `@Operation` annotations
- 35+ DTOs with `@Schema` descriptions and examples
- Request/response schemas
- JWT Bearer token support (click **Authorize** button)

### Swagger Hub / OpenAPI Export

To publish on **Swagger Hub** or import into tools like Postman:

> **Prasyarat:** Aplikasi harus running terlebih dahulu.

```bash
# Download OpenAPI spec as JSON
curl -o difabelzone-openapi.json http://localhost:8088/api/v1/public/api-docs/export.json

# Or access raw OpenAPI spec
curl http://localhost:8088/api/v1/api-docs | python3 -m json.tool
```

### Insomnia Collection

Import `insomnia-collection.json` into Insomnia for 16 pre-configured requests across 10 groups.

---

## Project Structure

```
DifabelZone/
├── backend/
│   ├── src/main/java/difabelzone/backend/
│   │   ├── config/                  # App configuration
│   │   │   ├── security/            # JWT, auth filter, user details
│   │   │   ├── CacheConfig.java     # Redis + in-memory cache
│   │   │   ├── CorsConfig.java      # CORS configuration
│   │   │   ├── DataInitializer.java # Seed data
│   │   │   ├── SecurityConfig.java  # Spring Security rules
│   │   │   ├── SwaggerConfig.java   # OpenAPI/SpringDoc config
│   │   │   ├── WebSocketConfig.java # WebSocket + ObjectMapper
│   │   │   └── RateLimitInterceptor.java
│   │   ├── controller/              # 27 REST controllers
│   │   ├── dto/
│   │   │   ├── request/             # Login, signup, order, etc.
│   │   │   └── response/            # ProductDTO, CartDTO, etc.
│   │   ├── entity/                  # 28 JPA entities + 3 join tables
│   │   ├── exception/               # Global exception handler
│   │   ├── repository/              # 28 Spring Data repositories
│   │   └── service/
│   │       ├── impl/                # Service implementations
│   │       └── interface/           # Service interfaces
│   ├── src/main/resources/
│   │   ├── application.yml          # Default config (H2 profile)
│   │   ├── application-h2.yml       # H2 in-memory settings
│   │   ├── application-dev.yml      # Local PostgreSQL settings
│   │   ├── application-docker.yml   # Docker PostgreSQL + Redis
│   │   └── db/migration/            # 8 Flyway migrations
│   ├── src/test/                    # 237 unit/integration tests
│   └── Dockerfile                   # Multi-stage Docker build
├── docker-compose.dev.yml           # Dev Docker (hot-reload)
├── docker-compose.local.yml         # Local production-like
├── .github/workflows/
│   └── ci.yml                       # Build + test on push/PR
├── Makefile                         # dev-up, test, build, etc.
└── insomnia-collection.json         # API request collection
```

---

## API Endpoints

### OpenAPI Export

Download OpenAPI specification for frontend development.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/public/api-docs/export.json` | Download OpenAPI spec as pretty-printed JSON |

### Authentication

User registration, login, and logout.

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/auth/refresh` | Refresh JWT token using refresh token |
| POST | `/auth/signin` | User login |
| POST | `/auth/signout` | Logout and blacklist JWT token, revoke refresh token |
| POST | `/auth/signup` | Register new user |
| GET | `/auth/user` | Get current user details with roles |
| GET | `/auth/username` | Get current authenticated username |

### Email Verification

Email verification via 6-digit OTP.

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/auth/send-otp` | Send/resend verification OTP |
| POST | `/auth/verify-otp` | Verify email with OTP |

### User Profile

User profile management.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/users/profile` | Get user profile |
| PUT | `/users/profile` | Update user profile |

### Category

Product category management.

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/admin/categories` | Create category |
| DELETE | `/admin/categories/{categoryId}` | Delete category |
| PUT | `/admin/categories/{categoryId}` | Update category |
| GET | `/public/categories` | Get all categories |

### Product

Product CRUD and search operations.

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/admin/categories/{categoryId}/products` | Create product |
| DELETE | `/admin/products/{productId}` | Delete product |
| PUT | `/admin/products/{productId}` | Update product |
| PUT | `/products/{productId}/image` | Update product image |
| GET | `/public/categories/{categoryId}/products` | Get products by category |
| GET | `/public/products` | Get all products |
| GET | `/public/products/keyword/{keyword}` | Search products by keyword |
| GET | `/public/products/{productId}` | Get product by ID |

### Product Image

Manage product image gallery.

| Method | Endpoint | Description |
|--------|----------|-------------|
| DELETE | `/admin/products/images/{imageId}` | Delete product image |
| POST | `/admin/products/{productId}/images` | Add product image |
| PUT | `/admin/products/{productId}/images/{imageId}/primary` | Set primary image |
| GET | `/public/products/{productId}/images` | Get product images |

### Review

Product reviews and ratings.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/public/products/{productId}/reviews` | Get reviews by product |
| GET | `/public/products/{productId}/reviews/accessibility-average` | Get average accessibility score |
| GET | `/public/products/{productId}/reviews/average` | Get average rating |
| POST | `/users/products/{productId}/reviews` | Create review |
| DELETE | `/users/products/{productId}/reviews/{reviewId}` | Delete review |
| PUT | `/users/products/{productId}/reviews/{reviewId}` | Update review |

### Artisan Profile

Public artisan storefront and seller profile management.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/public/artisans` | List artisans |
| GET | `/public/artisans/{userId}` | Get artisan profile |
| GET | `/public/artisans/{userId}/products` | Get artisan products |
| PUT | `/users/artisan-profile` | Update my artisan profile |
| POST | `/users/artisan-profile/picture` | Upload profile picture |

### Wishlist

User wishlist management.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/users/wishlist` | Get my wishlist |
| GET | `/users/wishlist/check/{productId}` | Check if product is in wishlist |
| DELETE | `/users/wishlist/products/{productId}` | Remove from wishlist |
| POST | `/users/wishlist/products/{productId}` | Add to wishlist |

### Cart

Shopping cart management.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/carts` | Get all carts |
| PUT | `/carts/products/{productId}/quantity/{operation}` | Update product quantity in cart |
| POST | `/carts/products/{productId}/quantity/{quantity}` | Add product to cart |
| DELETE | `/carts/{cartId}/product/{productId}` | Remove product from cart |
| GET | `/users/cart` | Get user cart |

### Address

Shipping address management.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/addresses` | Get all addresses |
| POST | `/addresses` | Create address |
| DELETE | `/addresses/{addressId}` | Delete address |
| GET | `/addresses/{addressId}` | Get address by ID |
| PUT | `/addresses/{addressId}` | Update address |
| GET | `/users/addresses` | Get user addresses |

### Coupon

Discount coupon management (admin) and application (user).

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/admin/coupons` | Get all coupons |
| POST | `/admin/coupons` | Create coupon |
| DELETE | `/admin/coupons/{couponId}` | Delete coupon |
| GET | `/admin/coupons/{couponId}` | Get coupon by ID |
| PUT | `/admin/coupons/{couponId}` | Update coupon |
| PATCH | `/admin/coupons/{couponId}/toggle` | Toggle coupon active status |
| POST | `/users/coupons/apply` | Apply coupon |

### Order

Order placement and history.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/users/orders` | Get my orders |
| POST | `/users/orders/payments/{paymentMethod}` | Place an order |

### Order Status

Order status tracking and updates.

| Method | Endpoint | Description |
|--------|----------|-------------|
| PUT | `/admin/orders/{orderId}/status` | Update order status |
| GET | `/users/orders/{orderId}/status` | Get order status history |

### Payment

Midtrans payment integration (Snap, status polling, webhook).

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/admin/payments/reconcile` | Reconcile pending Midtrans payments (Admin only) |
| POST | `/public/payments/midtrans/notification` | Midtrans payment notification webhook |
| POST | `/users/donations/{donationId}/midtrans/charge` | Charge donation via Midtrans Snap |
| GET | `/users/donations/{donationId}/midtrans/status` | Get Midtrans transaction status for a donation |
| POST | `/users/orders/{orderId}/midtrans/charge` | Charge order via Midtrans Snap |
| GET | `/users/orders/{orderId}/midtrans/status` | Get Midtrans transaction status |

### Payment Proof

Manual bank transfer proof upload and admin verification.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/admin/payments/proofs` | List all payment proofs |
| GET | `/admin/payments/proofs/pending` | List pending payment proofs |
| POST | `/admin/payments/proofs/{proofId}/approve` | Approve payment proof |
| POST | `/admin/payments/proofs/{proofId}/reject` | Reject payment proof |
| GET | `/users/orders/{orderId}/proof` | Get proof for my order |
| POST | `/users/orders/{orderId}/proof` | Upload payment proof |

### Custom Order

Personalized batik custom order requests.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/admin/custom-orders` | Get all custom orders |
| GET | `/admin/custom-orders/{customOrderId}` | Get custom order by ID (admin) |
| GET | `/admin/custom-orders/{customOrderId}/history` | Get custom order status history (admin) |
| PUT | `/admin/custom-orders/{customOrderId}/quote` | Quote custom order |
| PUT | `/admin/custom-orders/{customOrderId}/reject` | Reject custom order |
| PUT | `/admin/custom-orders/{customOrderId}/status` | Update custom order status |
| GET | `/users/custom-orders` | Get my custom orders |
| POST | `/users/custom-orders` | Create custom order |
| GET | `/users/custom-orders/{customOrderId}` | Get custom order by ID (customer) |
| PUT | `/users/custom-orders/{customOrderId}` | Update custom order |
| PUT | `/users/custom-orders/{customOrderId}/accept` | Accept quote |
| PUT | `/users/custom-orders/{customOrderId}/cancel` | Cancel custom order |
| GET | `/users/custom-orders/{customOrderId}/history` | Get custom order status history |

### Flash Sale

Flash sale management.

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/admin/flash-sales` | Create flash sale |
| DELETE | `/admin/flash-sales/{flashSaleId}` | Delete flash sale |
| GET | `/public/flash-sales` | Get active flash sales |

### Donation Wishlist

Public donation wishlists for assistive devices.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/public/donation-wishlists` | Get all donation wishlists |
| GET | `/public/donation-wishlists/{wishlistId}` | Get donation wishlist by ID |
| GET | `/public/donation-wishlists/{wishlistId}/donations` | Get donations for a wishlist |
| GET | `/users/donation-wishlists` | Get my donation wishlists |
| POST | `/users/donation-wishlists` | Create donation wishlist |
| DELETE | `/users/donation-wishlists/{wishlistId}` | Delete donation wishlist |
| PUT | `/users/donation-wishlists/{wishlistId}` | Update donation wishlist |
| PUT | `/users/donation-wishlists/{wishlistId}/close` | Close wishlist |
| POST | `/users/donation-wishlists/{wishlistId}/donate` | Donate to a wishlist |
| GET | `/users/donations` | Get my donations |

### History & Recommendations

Search history, recently viewed products, and accessibility-based recommendations.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/public/products/{productId}/recommendations` | Similar product recommendations |
| DELETE | `/users/history` | Clear my history |
| GET | `/users/history/products` | Get recently viewed products |
| POST | `/users/history/products/{productId}/view` | Record a product view |
| GET | `/users/history/search` | Get my search history |
| POST | `/users/history/search` | Record a search |

### Message

Messaging between users.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/users/messages` | Get all conversations |
| POST | `/users/messages` | Send message |
| GET | `/users/messages/conversation` | Get conversation |
| GET | `/users/messages/unread-count` | Get unread message count |
| PUT | `/users/messages/{messageId}/read` | Mark message as read |

### Notification

User notifications management.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/users/notifications` | Get notifications |
| PUT | `/users/notifications/read-all` | Mark all notifications as read |
| GET | `/users/notifications/unread-count` | Get unread notification count |
| DELETE | `/users/notifications/{notificationId}` | Delete notification |
| PUT | `/users/notifications/{notificationId}/read` | Mark notification as read |

### Blog

Educational content and social campaign stories about batik and disability empowerment.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/admin/blog-posts` | Get all blog posts (admin) |
| POST | `/admin/blog-posts` | Create blog post |
| DELETE | `/admin/blog-posts/{postId}` | Delete blog post (admin) |
| GET | `/admin/blog-posts/{postId}` | Get blog post by ID (admin) |
| PUT | `/admin/blog-posts/{postId}` | Update blog post (admin) |
| PUT | `/admin/blog-posts/{postId}/publish` | Publish blog post (admin) |
| PUT | `/admin/blog-posts/{postId}/unpublish` | Unpublish blog post (admin) |
| GET | `/public/blog-categories` | List blog categories |
| GET | `/public/blog-posts` | List published posts |
| GET | `/public/blog-posts/{slug}` | Get published post by slug |

### Admin Badge

Admin manages Disability-Owned Business (DOB) badge verification.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/admin/badges/pending` | List pending badge verifications |
| POST | `/admin/badges/{userId}/approve` | Approve DOB badge for a user |
| POST | `/admin/badges/{userId}/reject` | Reject/remove DOB badge for a user |
| POST | `/users/badges/request` | Register as DOB (seller) — request badge |

### Dashboard

Admin dashboard statistics.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/admin/dashboard` | Get dashboard stats |

### Sales Report

Sales reporting and analytics (Admin only).

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/admin/reports/daily` | Get daily sales report |
| GET | `/admin/reports/monthly` | Get monthly sales report |
| GET | `/admin/reports/yearly` | Get yearly sales report |

---

## Authentication Flow

```
                    ┌───────────────────────┐
                    │     Client/App        │
                    └──┬────────────────┬───┘
                       │                │
                1. POST /auth/signin    │
                       │                │
                       ▼                │
            ┌──────────────────┐        │
            │  AuthController  │        │
            │  authenticate()  │        │
            └────────┬─────────┘        │
                     │                  │
                     ▼                  │
            ┌──────────────────┐        │
            │  Authentication  │        │
            │  Manager         │        │
            └────────┬─────────┘        │
                     │                  │
              ┌──────┴──────┐           │
              ▼              ▼           │
       ┌──────────┐  ┌──────────┐       │
       │ JWTUtils │  │ Refresh  │       │
       │ (access) │  │ Token    │       │
       └────┬─────┘  │ Service  │       │
            │        └────┬─────┘       │
            ▼              ▼             │
      ┌────────────────────────┐         │
      │ Response: jwtToken +   │         │
      │ refreshToken + cookies │         │
      └───────────┬────────────┘         │
                  │                      │
          2. Bearer jwtToken             │
          in Authorization header        │
                  │                      │
                  ▼                      │
          ┌──────────────┐              │
          │ AuthTokenFilter             │
          │ validates JWT │              │
          └──────┬───────┘              │
                 ▼                      │
          ┌──────────────┐              │
          │ SecurityContext             │
          │ setPrincipal │              │
          └──────┬───────┘              │
                 ▼                      │
          ┌──────────────┐              │
          │  Controller  │              │
          │ @PreAuthorize│              │
          └──────────────┘              │
                                        │
          3. POST /auth/refresh         │
          (when access token expires)   │
                  │                     │
                  ▼                     │
          ┌──────────────┐             │
          │ New jwtToken │──────────────┘
          └──────────────┘
```

### Token Details

| Token | Lifetime | Storage | Usage |
|-------|----------|---------|-------|
| Access (JWT) | 30 min | Cookie + Body | `Authorization: Bearer <token>` |
| Refresh (UUID) | 7 days | Cookie + Body | `POST /auth/refresh` |

---

## Testing

```bash
cd backend

# Run all tests (237 tests)
./mvnw test

# Run specific test class
./mvnw test -Dtest=ProductServiceTest

# Run with coverage report
./mvnw test jacoco:report
# Report: target/site/jacoco/index.html
```

### Test Breakdown

| Test Class | Type | Count |
|-----------|------|-------|
| AddressServiceTest | Unit | 10 |
| CartServiceTest | Unit | 10 |
| CategoryServiceTest | Unit | 6 |
| DonationWishlistServiceTest | Unit | 10 |
| FlashSaleServiceTest | Unit | 6 |
| NotificationServiceTest | Unit | 8 |
| OrderServiceTest | Unit | 6 |
| ProductServiceTest | Unit | 9 |
| ReviewServiceTest | Unit | 8 |
| WishlistServiceTest | Unit | 8 |
| AuthControllerTest | Integration | 7 |
| CategoryControllerTest | Integration | 5 |
| ProductControllerTest | Integration | 5 |
| MyGlobalExceptionHandlerTest | Unit | 5 |
| AuthUtilTest | Unit | 3 |
| **Total** | | **106** |

---

## Makefile Commands

| Command | Description |
|---------|-------------|
| `make dev-up` | Start dev Docker Compose (PostgreSQL + Redis + hot-reload) |
| `make dev-down` | Stop dev containers |
| `make dev-logs` | Tail dev logs |
| `make build` | Build JAR locally |
| `make test` | Run all tests |
| `make run-h2` | Run app with H2 profile |
| `make clean` | Clean build artifacts |

---

## Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feat/my-feature`
3. Make changes and ensure tests pass: `./mvnw test`
4. Commit: `git commit -m "feat: my feature"`
5. Push: `git push origin feat/my-feature`
6. Open a Pull Request

---

## License

MIT License — see LICENSE file for details.
