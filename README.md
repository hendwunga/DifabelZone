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
- [Deployment](#deployment)
- [CI/CD Pipeline](#cicd-pipeline)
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
| **CI/CD** | GitHub Actions |
| **Orchestration** | Kubernetes (K8s manifests included) |
| **Monitoring** | Spring Actuator + Prometheus |

---

## Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                         Client (curl / Swagger / App)              │
└──────────────────────────┬──────────────────────────────────────────┘
                           │ HTTP/HTTPS
                           ▼
┌──────────────────────────────────────────────────────────────────────┐
│                     Spring Security Filter Chain                    │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────────────┐   │
│  │ CORS     │→→→ AuthToken │→→→ RateLimit │→→→ Exception      │   │
│  │ Filter   │    │ Filter   │    │ Intercept │    │ Translation   │   │
│  └──────────┘  └──────────┘  └──────────┘  └──────────────────┘   │
└──────────────────────────────────┬───────────────────────────────────┘
                                   ▼
┌──────────────────────────────────────────────────────────────────────┐
│   Context Path: /api/v1                                             │
│                                                                     │
│  ┌────────────┐  ┌──────────┐  ┌──────────┐  ┌──────────────────┐ │
│  │ Controllers │  │ Services │  │Repository│  │    External      │ │
│  │ (REST)      │→→→│ (Business│→→→│  (JPA)   │→→→│    Services     │ │
│  │ 19 classes  │  │  Logic)  │  │          │  │  (SendGrid,etc) │ │
│  └────────────┘  └──────────┘  └──────────┘  └──────────────────┘ │
└──────────────────────────────────┬───────────────────────────────────┘
                                   ▼
        ┌────────────────────┬──────────────┬────────────────────┐
        ▼                    ▼              ▼                    ▼
┌──────────────┐   ┌──────────────┐   ┌────────┐   ┌──────────────┐
│  PostgreSQL  │   │    Redis     │   │  H2    │   │  Filesystem  │
│  (docker)    │   │   (cache)     │   │ (dev)  │   │  (images/)   │
└──────────────┘   └──────────────┘   └────────┘   └──────────────┘
```

### Layer Description

| Layer | Responsibility |
|-------|---------------|
| **Controllers** | HTTP request handling, validation, response formatting (19 controllers) |
| **Services** | Business logic, transaction management, external service calls |
| **Repositories** | Database access via Spring Data JPA (22 repositories) |
| **Config** | Security, caching, WebSocket, CORs, rate limiting, OpenAPI |
| **DTOs** | Request/response data transfer objects with `@Schema` annotations (35+ DTOs) |
| **Entities** | JPA entity classes mapped to PostgreSQL tables (22 entities) |

---

## Entity Relationship

```
User (1)───(N) Address                 User (1)───(N) Order
User (1)───(N) Cart ──(N) CartItem     Order (1)───(N) OrderItem
User (1)───(1) Cart                    Order (1)───(N) OrderStatusHistory
User (1)───(N) Review                  Order (1)───(1) Payment
User (1)───(N) Wishlist                Order (N)───(1) Coupon
User (1)───(N) Message (sender)
User (1)───(N) Notification            Product (1)───(N) ProductImage
User (1)───(N) DonationWishlist        Product (1)───(N) Review
User (1)───(N) Donation                Product (1)───(1) FlashSale
User (M)───(M) Role                    Product (N)───(1) Category
                                       Product (M)───(M) AccessibilityAttribute
User (1)───(N) RefreshToken
```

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
| `docker-compose.prod.yml` | Production (pulls image from GHCR) |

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

- All 19 controllers documented with `@Tag` and `@Operation` annotations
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
│   │   ├── controller/              # 19 REST controllers
│   │   ├── dto/
│   │   │   ├── request/             # Login, signup, order, etc.
│   │   │   └── response/            # ProductDTO, CartDTO, etc.
│   │   ├── entity/                  # 22 JPA entities
│   │   ├── exception/               # Global exception handler
│   │   ├── repository/              # 22 Spring Data repositories
│   │   └── service/
│   │       ├── impl/                # Service implementations
│   │       └── interface/           # Service interfaces
│   ├── src/main/resources/
│   │   ├── application.yml          # Default config (H2 profile)
│   │   ├── application-h2.yml       # H2 in-memory settings
│   │   ├── application-dev.yml      # Local PostgreSQL settings
│   │   ├── application-docker.yml   # Docker PostgreSQL + Redis
│   │   └── db/migration/            # 8 Flyway migrations
│   ├── src/test/                    # 106 unit/integration tests
│   └── Dockerfile                   # Multi-stage Docker build
├── docker-compose.dev.yml           # Dev Docker (hot-reload)
├── docker-compose.local.yml         # Local production-like
├── docker-compose.prod.yml          # Production deployment
├── k8s/                             # Kubernetes manifests
│   ├── namespace.yaml
│   ├── deployment.yaml
│   ├── service.yaml
│   ├── configmap.yaml
│   ├── hpa.yaml
│   ├── ingress.yaml
│   └── kustomization.yaml
├── scripts/
│   ├── setup-vps.sh                 # One-command VPS setup
│   └── deploy.sh                    # Pull + restart + health check
├── .github/workflows/
│   ├── ci.yml                       # Build + test on push/PR
│   └── deploy.yml                   # Build image + SSH deploy
├── Makefile                         # dev-up, test, build, etc.
└── insomnia-collection.json         # API request collection
```

---

## API Endpoints

### Public (no auth required)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/public/categories` | List all categories |
| GET | `/public/products` | List products (paginated, searchable) |
| GET | `/public/products/{id}` | Product details |
| GET | `/public/products/{id}/reviews` | Product reviews |
| GET | `/public/products/{id}/images` | Product images |
| GET | `/public/flash-sales` | Active flash sales |
| GET | `/public/donation-wishlists` | Public donation wishlists |
| GET | `/public/api-docs/export.json` | Download OpenAPI spec |
| POST | `/auth/signin` | Login |
| POST | `/auth/signup` | Register |
| GET | `/auth/username` | Get username (auth optional) |
| POST | `/auth/refresh` | Refresh JWT token |

### User (authenticated)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/users/profile` | Get user profile |
| PUT | `/users/profile` | Update profile |
| GET | `/users/cart` | Get cart contents |
| POST | `/users/cart/products/{id}/qty/{qty}` | Add to cart |
| PUT | `/users/cart/update` | Update cart item |
| DELETE | `/users/cart/products/{id}` | Remove from cart |
| GET | `/users/orders` | List user orders |
| POST | `/users/orders/payments/{method}` | Place order |
| GET | `/users/orders/{id}/status` | Order status history |
| GET | `/users/addresses` | List addresses |
| POST | `/users/addresses` | Create address |
| GET | `/users/wishlist` | List wishlist items |
| POST | `/users/wishlist/products/{id}` | Add to wishlist |
| GET | `/users/notifications` | List notifications |
| POST | `/users/donation-wishlists` | Create wishlist |
| POST | `/users/donation-wishlists/{id}/donate` | Donate to wishlist |
| POST | `/users/badges/request` | Request DOB badge |
| POST | `/users/messages` | Send message |
| POST | `/auth/signout` | Logout |

### Admin (ROLE_ADMIN required)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/admin/dashboard` | Dashboard stats |
| POST | `/admin/categories` | Create category |
| PUT | `/admin/categories/{id}` | Update category |
| DELETE | `/admin/categories/{id}` | Delete category |
| POST | `/admin/categories/{id}/products` | Create product |
| PUT | `/admin/products/{id}` | Update product |
| DELETE | `/admin/products/{id}` | Delete product |
| POST | `/admin/products/{id}/images` | Upload product image |
| POST | `/admin/flash-sales` | Create flash sale |
| DELETE | `/admin/flash-sales/{id}` | Delete flash sale |
| POST | `/admin/coupons` | Create coupon |
| PUT | `/admin/orders/{id}/status` | Update order status |
| GET | `/admin/reports/daily` | Daily sales report |
| GET | `/admin/reports/monthly` | Monthly sales report |
| GET | `/admin/reports/yearly` | Yearly sales report |
| GET | `/admin/badges/pending` | List pending badge requests |
| POST | `/admin/badges/{id}/approve` | Approve DOB badge |
| POST | `/admin/badges/{id}/reject` | Reject DOB badge |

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

# Run all tests (106 tests)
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

## Deployment

### Production (VPS)

```bash
# 1. SSH into VPS
ssh root@your-vps-ip

# 2. One-command setup (installs Docker, creates /opt/difabelzone)
curl -fsSL https://raw.githubusercontent.com/hendwunga/DifabelZone/main/scripts/setup-vps.sh | bash

# 3. Configure environment
nano /opt/difabelzone/.env
# Set: DB_PASSWORD, JWT_SECRET, RECAPTCHA_SECRET_KEY, SENDGRID_API_KEY

# 4. Deploy (manual)
bash /opt/difabelzone/scripts/deploy.sh
```

### CI/CD (GitHub Actions)

Push to `main` or tag `v*` triggers:

1. **Test** — `./mvnw test` (106 tests)
2. **Build** — `./mvnw package -DskipTests`
3. **Docker** — Build & push image to `ghcr.io`
4. **Deploy** — SSH into VPS, pull new image, restart

**Required GitHub Secrets:**

| Secret | Description |
|--------|-------------|
| `DEPLOY_HOST` | VPS IP address |
| `DEPLOY_USER` | SSH username (usually `root`) |
| `DEPLOY_SSH_KEY` | SSH private key |
| `DEPLOY_PORT` | SSH port (optional, default 22) |

### Kubernetes

K8s manifests in `k8s/`:

```bash
kubectl apply -k k8s/
```

Includes: Namespace, Deployment, Service, Ingress, HPA, ConfigMap, Secret.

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

## CI/CD Pipeline

```
Push to main / tag v*
         │
         ▼
  ┌──────────────┐
  │  ci.yml      │
  │  - test      │
  │  - build     │
  └──────┬───────┘
         │ on success
         ▼
  ┌──────────────┐
  │  deploy.yml  │
  │  - Build &   │
  │    Push      │
  │    Docker    │
  │    Image     │
  ├──────────────┤
  │  - SSH into  │
  │    VPS       │
  │  - Pull &    │
  │    Restart   │
  └──────────────┘
```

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
