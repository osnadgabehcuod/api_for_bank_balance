# Enterprise Core Banking & Funds Transfer API

A cloud-native, fault-tolerant core banking microservice built with **Java 21**, **Spring Boot 3**, **Spring Security (JWT)**, **PostgreSQL 16**, and **Apache Kafka**, containerized with a multi-stage **Docker** build and provisioned on **AWS (ECS Fargate & RDS)** via **Terraform**. Designed to simulate institutional payment processing with strict ACID guarantees, concurrency controls, and regulatory auditability.

---

## System Architecture

### Cloud Production Architecture (AWS Terraform)
```mermaid
flowchart LR
    Client["Client / Swagger UI"] -->|HTTP :80| ALB["AWS Application Load Balancer<br/>(Public Subnets)"]
    ALB -->|Port :8080| ECS["ECS Fargate Container<br/>Spring Boot 3 API (Java 21)<br/>(Private Subnets)"]
    ECS -->|JDBC :5432<br/>FOR UPDATE Locks| RDS[("AWS RDS PostgreSQL 16<br/>Encrypted + Daily Backups<br/>(Private Subnets)")]
    ECS -->|Async Events| Kafka["Apache Kafka<br/>Topic: transfer-events"]
    Kafka --> Worker["NotificationConsumer<br/>(Async Receipts & Audit)"]
    ECS -.->|Logs & Metrics| CW["AWS CloudWatch<br/>Logs & CPU Alarms"]
    Secrets["AWS Secrets Manager / Env Vars"] -.->|Injects DB & JWT Secrets| ECS
```

### Internal Service Flow
```text
[JwtAuthFilter] ──► [GlobalExceptionHandler (RFC 7807)]
       │
       ▼
[AccountController] ──► [AccountService]
                         • Idempotency-Key Verification (TransactionRecord)
                         • Pessimistic Locking (Deadlock-Safe ID Ordering)
                         • BigDecimal Financial Precision (NUMERIC 19,4)
                         • Ownership Authorization (ownerUsername)
```

---

## Key Engineering & Security Highlights

* **Concurrency & Double-Spending Prevention:** Uses `LockModeType.PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) inside `@Transactional` boundaries to prevent race conditions during concurrent transfers.
* **Deterministic Deadlock Prevention:** Sorts account row locks in ascending primary-key order (`Math.min` → `Math.max`) before executing transfers, eliminating circular wait deadlocks under high load.
* **Idempotency Control:** Enforces unique `Idempotency-Key` headers on transfer requests, persisting immutable `TransactionRecord` receipts to prevent duplicate charges during network retries.
* **Financial Precision:** Uses `BigDecimal` (`NUMERIC(19,4)`) across all entities, DTOs, and database schemas to eliminate floating-point rounding discrepancies.
* **Stateless JWT Authentication & Ownership Enforcement:** Secures endpoints using `io.jsonwebtoken` (JJWT) with externalized cryptographic keys (`@Value("${jwt.secret}")`) and verifies account ownership (`ownerUsername`) prior to moving funds.
* **Event-Driven Decoupling:** Publishes `TransferCompletedEvent` payloads to **Apache Kafka** upon transaction commit so downstream receipt workers (`NotificationConsumer`) process asynchronously without blocking API latency.
* **Standardized Enterprise Error Handling:** Implements RFC 7807 `ProblemDetail` responses via `@RestControllerAdvice` (`GlobalExceptionHandler`) to translate business rule violations and validation errors into structured `400 Bad Request` responses.
* **Production Container Hardening:** Multi-stage `Dockerfile` compiles with Maven/JDK 21 and ships on a minimal `eclipse-temurin:21-jre-alpine` runtime running as a non-root user (`bankuser`) with container-aware JVM memory limits (`MaxRAMPercentage=75.0`).
* **Zero-Trust AWS Infrastructure (IaC):** Terraform provisions an isolated multi-AZ VPC with public/private subnets, tiered Security Groups (ALB → ECS → RDS), encrypted RDS PostgreSQL, ECR, and CloudWatch monitoring.

---

## Project Structure

```text
├── src/
│   ├── main/java/com/example/demo/
│   │   ├── controller/       # REST endpoints (AccountController, AuthController)
│   │   ├── service/          # Transactional business logic & Kafka event consumers
│   │   ├── repository/       # Spring Data JPA interfaces & pessimistic lock queries
│   │   ├── model/            # JPA entities (Account, TransactionRecord)
│   │   ├── dto/              # Request/event payloads (TransferRequest, TransferCompletedEvent)
│   │   ├── security/         # JWT filter, token utility, and Spring Security config
│   │   └── exception/        # Global RFC 7807 ProblemDetail exception handler
│   ├── main/resources/       # Externalized application.properties with env fallbacks
│   └── test/                 # JUnit 5 & Mockito unit tests (AccountServiceTest)
├── terraform/
│   ├── main.tf               # VPC, Security Groups, ECR, RDS, CloudWatch, ECS Fargate
│   └── variables.tf          # Parameterized region, naming, and sensitive credentials
├── Dockerfile                # Multi-stage Alpine production container build
├── docker-compose.yml        # Local PostgreSQL, Kafka & API orchestration
└── pom.xml                   # Maven dependencies (Java 21, Spring Boot, JPA, Kafka, JJWT)
```

---

## API Documentation & Interactive Swagger UI

Once running locally, explore and test endpoints interactively via OpenAPI 3 / Swagger UI:
* `http://localhost:8080/swagger-ui/index.html`

### 1. Authentication

| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Authenticates credentials and returns a signed 1-hour JWT bearer token. | No |

### 2. Accounts & Transfers

| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/accounts` | Creates a new bank account bound to the authenticated user. | Yes (`Bearer <JWT>`) |
| `GET` | `/api/v1/accounts` | Retrieves all registered bank accounts. | Yes (`Bearer <JWT>`) |
| `GET` | `/api/v1/accounts/{id}` | Retrieves a specific account by its database ID. | Yes (`Bearer <JWT>`) |
| `POST` | `/api/v1/accounts/transfer` | Executes an atomic, idempotent, deadlock-safe funds transfer. | Yes (`Bearer <JWT>`) |

#### Sample Transfer Request (`POST /api/v1/accounts/transfer`)
*Required Header:* `Idempotency-Key: tx-1001`
```json
{
  "sourceAccountId": 1,
  "targetAccountId": 2,
  "amount": 250.00
}
```

#### Sample RFC 7807 Error Response (`400 Bad Request`)
```json
{
  "type": "https://bank.local",
  "title": "Transaction Rejected!",
  "status": 400,
  "detail": "Insufficient funds for this transaction!",
  "instance": "/api/v1/accounts/transfer",
  "timestamp": "2026-11-21T15:41:02.102451Z"
}
```

---

## Local Setup & Execution

### Option 1: Run with Docker Compose
1. **Build the multi-stage production image:**
   ```bash
   docker build -t bank-api:latest .
   ```
2. **Start local PostgreSQL, Kafka, and API services:**
   ```bash
   docker compose up -d
   ```

### Option 2: Run Locally with Maven
Ensure PostgreSQL (`localhost:5432`, database `bankcore`) and Apache Kafka (`localhost:9092`) are running, then execute:
```bash
./mvnw spring-boot:run
```

### Run Automated Unit Tests
```bash
./mvnw test
```

---

## Cloud Deployment (AWS Terraform)

The `terraform/` directory contains the Infrastructure-as-Code configuration for AWS ECS Fargate and RDS PostgreSQL.

```bash
cd terraform
terraform init
terraform plan -var="db_password=YOUR_SECURE_DB_PASSWORD" -var="jwt_secret=YOUR_JWT_SECRET"
terraform apply
```
