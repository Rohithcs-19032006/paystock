# PayStock - Multi-Runtime Microservices E-Commerce

PayStock is a distributed e-commerce backend demonstrating the Saga pattern across two independent runtimes:
- **order-service**: Java 21, Spring Boot 3.2, PostgreSQL, Saga Orchestrator.
- **payment-service**: .NET 8, ASP.NET Core, EF Core with Npgsql, PostgreSQL.
- **frontend**: Vite + React + TypeScript + Nginx.

---

## 1. Prerequisites
- Docker Desktop (WSL 2 backend enabled on Windows).
- (Optional for running tests on host) Java 21 JDK, Maven 3.9+, and .NET 8 SDK.

---

## 2. Quick Start: Running with Docker Compose

### Development Mode (Recommended)
Enables `/dev/token` for instant authentication and fast UI sign-in:

```powershell
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d --build
```

### Production / Default Mode
Runs without the development token endpoint (requires real JWTs):

```powershell
docker compose up -d --build
```

### Stopping the Stack
```powershell
docker compose down
```
To remove persistent database volumes and start completely fresh:
```powershell
docker compose down -v
```

---

## 3. Service Ports & URLs

| Service | Port | Description |
| :--- | :--- | :--- |
| **Frontend UI** | `http://localhost:3001` | React Single Page Application |
| **Order Service** | `http://localhost:8080` | Spring Boot Orchestrator & Catalog API |
| **Order Swagger** | `http://localhost:8080/swagger-ui.html` | OpenAPI documentation |
| **Payment Service** | `http://localhost:8081` | ASP.NET Core Payment & Gateway API |
| **Order DB** | `localhost:5432` | PostgreSQL (Database: `orderdb`) |
| **Payment DB** | `localhost:5432` (internal network) | PostgreSQL (Database: `paymentdb`) |

---

## 4. Using the Web Frontend

1. Open your browser and navigate to:
   **`http://localhost:3001`**
2. **Sign In**:
   - In Development Mode: Click **"Sign in as CUSTOMER"** (for standard shopping) or **"Sign in as ADMIN"** (for inventory management).
   - In Production Mode: Paste your JWT Bearer token into the token area.
3. **Customer Operations**:
   - Browse products, add quantities to cart, and click **Submit Order**.
   - Monitor the Saga lifecycle live (`PENDING` -> `STOCK_RESERVED` -> `CONFIRMED`).
   - If stock is insufficient, the order will fail with `REJECTED`.
   - Cancel confirmed orders to trigger compensatory stock release and payment refund.
4. **Admin Operations** (Available when signed in as `ADMIN`):
   - Switch to **Admin View** from the top header.
   - Add new products to the catalog.
   - Adjust product inventory counts in real time.
   - Audit all customer orders and examine audit status history timelines.

---

## 5. Running Automated Tests on Host (Optional)

### Java Tests (order-service)
Java tests run against a standalone PostgreSQL container:

```powershell
# 1. Start test database container if not already running
docker run -d --name test-pg -p 5440:5432 -e POSTGRES_USER=test -e POSTGRES_PASSWORD=test -e POSTGRES_DB=testdb postgres:16

# 2. Run test suite
$env:JAVA_TOOL_OPTIONS="-Duser.timezone=Asia/Kolkata"
C:\tools\apache-maven-3.9.9\bin\mvn.cmd -f order-service/pom.xml test
Remove-Item Env:JAVA_TOOL_OPTIONS
```

### .NET Tests (payment-service)
```powershell
dotnet test .\payment-service-tests
```
