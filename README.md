# VCN Email Parser - Automated B2B Virtual Card Payment Processing

Replaces the Billtrust email parsing system with an in-house automated pipeline for processing Mastercard Virtual Card Numbers (VCN) in B2B payments. Achieves "submerged payments" -- zero human intervention from email receipt to transaction authorization.

## Real-World Flow

```
1. Buyer (TravelMania) initiates payment to Supplier (ABZ Airways)
2. Issuer Bank (ABC Credit Union) issues VCN via Mastercard In Control
3. Mastercard emails encrypted VCN details to the Supplier
4. Supplier's system (this app) auto-extracts VCN from the email  <-- replaces Billtrust
5. VCN is decrypted, validated, and the transaction is authorized
```

## Architecture

```
React UI --REST/WS--> Spring Boot Gateway
                         |-- Email Ingestion (Mock/IMAP/Graph API)
                         |-- Parsing Engine (Body/PDF/CSV strategies)
                         |-- Decryption & Validation (Base64 demo / AES-RSA production)
                         |-- Secondary Auth (OTP/Credential verification)
                         +-- System of Record (H2 in-memory DB)
```

### Event-Driven Pipeline

Services communicate via Spring Application Events in a synchronous chain:

```
EmailReceivedEvent --> VcnParsedEvent --> VcnDecryptedEvent --> AuthCompletedEvent
```

### Workflow Stages

| Stage | Description |
|-------|-------------|
| EMAIL_RECEIVED | Mastercard VCN email ingested from provider |
| VCN_PARSED | Card number, expiry, CVV, amount extracted via regex |
| VCN_DECRYPTED | Encrypted fields decoded, amount/supplier/expiry validated |
| AUTH_COMPLETED | Credential verification passed, transaction saved as AUTHORIZED |

## B2B Ecosystem Actors

| Actor | Example | Role |
|-------|---------|------|
| Retail Customer | John Doe | Books services via the B2B customer |
| B2B Customer | TravelMania Inc. | Travel agency processing payments (buyer) |
| Service Providers | ABZ Airways, XYZ Hotels | Suppliers receiving virtual card payments |
| Network | Mastercard | Generates VCN via In Control platform and emails to supplier |
| Issuer Bank | ABC Credit Union | Approves and authorizes VCN transactions |

## Quick Start

### Prerequisites
- Java 17 (Java 25 is incompatible with Gradle 8.5)
- Node.js 18+
- npm 9+

### Run Backend
```bash
cd backend
JAVA_HOME=/path/to/java17 ./gradlew :gateway:bootRun
```
Backend starts at http://localhost:8080

### Run Frontend
```bash
cd frontend
npm install
npm run dev
```
Frontend starts at http://localhost:3000 (proxies /api and /ws to backend)

### Docker Compose
```bash
docker-compose up --build
```

### Production Build
```bash
cd backend
JAVA_HOME=/path/to/java17 ./gradlew :gateway:bootJar
java -jar gateway/build/libs/gateway-*.jar
```

## Runtime Architecture

There is no external application server (Tomcat, JBoss, WebSphere). Spring Boot embeds **Apache Tomcat** inside the application JAR, so the server is part of the application itself.

| Component | Runtime | Port | Details |
|-----------|---------|------|---------|
| Backend | Embedded Tomcat via Spring Boot | 8080 | Single JVM process: REST API + WebSocket + H2 DB |
| Frontend | Vite dev server (dev) / Nginx (prod) | 3000 | Proxies `/api` and `/ws` to backend |
| Database | H2 in-memory (embedded in same JVM) | N/A | No external DB server needed |

**Dev mode:** `./gradlew :gateway:bootRun` starts the embedded Tomcat with hot-reload.

**Production:** `java -jar gateway-*.jar` runs the same embedded Tomcat from a fat JAR. No WAR deployment, no external server installation required.

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | /api/payments/simulate | Trigger a simulated B2B payment flow |
| GET | /api/transactions | List all processed transactions |
| GET | /api/workflow/{transactionId} | Get full workflow details (email, parsed VCN, decrypted data) |
| WS | /ws/workflow | Real-time workflow stage updates via STOMP over WebSocket |

### Simulate Payment Request
```json
{
  "customerName": "TravelMania Inc.",
  "supplierName": "ABZ Airways",
  "amount": 5000,
  "issuerName": "ABC Credit Union"
}
```

## Project Structure

```
emailparser/
|-- frontend/               React + TypeScript + Vite + Tailwind CSS
|-- backend/
    |-- common/             Shared events, models, exceptions
    |-- email-ingestion/    Email provider strategy (Mock, IMAP, Graph API)
    |-- parsing-engine/     VCN extraction via regex (body, PDF, CSV strategies)
    |-- decryption-service/ Base64 decoding + amount/supplier/expiry validation
    |-- auth-service/       Credential verification (stub in demo)
    |-- system-of-record/   H2 in-memory DB, stores AUTHORIZED transactions
    +-- gateway/            REST API, WebSocket broadcaster, workflow detail store
```

## Backend Module Details

### 1. Common Module (`backend/common`)

Shared contracts used by all other modules. Contains no business logic.

| Package | Key Classes | Description |
|---------|-------------|-------------|
| `model` | `IngestedEmail` | Record: messageId, from, subject, receivedAt, bodyText, bodyHtml, attachments |
| `model` | `ParsedVcnData` | Record: transactionRef, encrypted card/expiry/CVC, issuer, supplier, amount |
| `model` | `DecryptedVcnPayload` | Record: decrypted card data + validation results (amountValid, supplierValid, notExpired) |
| `model` | `ValidationResult` | Enum: VALID, INVALID_AMOUNT, INVALID_SUPPLIER, EXPIRED, DECRYPTION_FAILED |
| `model` | `WorkflowStage` | Enum: EMAIL_RECEIVED, VCN_PARSED, VCN_DECRYPTED, AUTH_COMPLETED, FAILED |
| `model` | `WorkflowStatus` | Record: transactionId, stage, message, timestamp |
| `event` | `EmailReceivedEvent` | Published when email ingested |
| `event` | `VcnParsedEvent` | Published when VCN data extracted |
| `event` | `VcnDecryptedEvent` | Published when card decrypted and validated |
| `event` | `AuthCompletedEvent` | Published when secondary auth completes |
| `exception` | `VcnParsingException`, `VcnDecryptionException` | Domain-specific exceptions |

### 2. Email Ingestion Module (`backend/email-ingestion`)

Handles email acquisition from various sources using the **Strategy Pattern**.

| Class | Role |
|-------|------|
| `EmailProvider` (interface) | Strategy contract: `fetchNextEmail()`, `getProviderName()` |
| `MockEmailProvider` | Demo implementation: generates Mastercard VCN emails with Base64-encrypted card data. Queues emails via `ConcurrentLinkedQueue`. Simulates emails from `vcn-notifications@mastercard-incontrol.com` |
| `EmailIngestionService` | Orchestrator: receives `SimulatePaymentRequest`, generates transaction ID (`TXN-{yyyyMMdd}-{uuid}`), triggers MockEmailProvider, publishes `EmailReceivedEvent` |
| `SimulatePaymentRequest` | Record: customerName, supplierName, amount, issuerName |

**Email format generated:**
- From: `vcn-notifications@mastercard-incontrol.com`
- Subject: `Mastercard VCN Payment Notification - {supplier} - Ref: {txnRef}`
- Body contains: transaction ref, cardholder, supplier, issuing bank, amount, encrypted card details (`ENC[base64]`)

### 3. Parsing Engine Module (`backend/parsing-engine`)

Extracts VCN data from email content using the **Strategy Pattern** with ordered strategies.

| Class | Role |
|-------|------|
| `ParserStrategy` (interface) | Strategy contract: `parse()`, `supports()`, `getStrategyName()` |
| `EmailBodyParser` (`@Order(1)`) | Highest priority. Parses plain text body first, falls back to HTML (stripped tags) |
| `PdfAttachmentParser` (`@Order(2)`) | Extracts text from PDF attachments via Apache Tika |
| `CsvAttachmentParser` (`@Order(3)`) | Parses CSV attachments using column-name matching |
| `VcnPatternExtractor` | Regex-based field extraction engine |
| `ParsingEngineService` | Listens for `EmailReceivedEvent`, iterates strategies until one succeeds, publishes `VcnParsedEvent` |

**Regex patterns used by `VcnPatternExtractor`:**

| Field | Pattern |
|-------|---------|
| Transaction Ref | `TXN-\d{8}-\w+` |
| Card Number | `Card Number: ENC[...]` (labelled) or first `ENC[...]` (fallback) |
| Expiry | `Expiry: ENC[...]` |
| CVV | `CVV: ENC[...]` or `CVC: ENC[...]` |
| Amount | `$X,XXX.XX` |
| Supplier | `Supplier: ...` |
| Cardholder | `Cardholder: ...` |

### 4. Decryption Service Module (`backend/decryption-service`)

Decrypts encrypted card fields and runs multi-step validation.

| Class | Role |
|-------|------|
| `VcnDecryptor` | Strips `ENC[...]` envelope, Base64-decodes content. Static `mask()` method for safe logging (`****1234`) |
| `AmountValidator` | Compares expected vs actual amount with $0.01 tolerance |
| `SupplierValidator` | Case-insensitive supplier name comparison |
| `DecryptionService` | Listens for `VcnParsedEvent`. Runs 4-step pipeline: (1) Decrypt card fields, (2) Validate amount, (3) Validate supplier, (4) Check expiry. Publishes `VcnDecryptedEvent` |

**Security:** Decrypted card numbers are never logged in full. Only masked values (`****XXXX`) appear in logs.

**Validation results:** `VALID`, `INVALID_AMOUNT`, `INVALID_SUPPLIER`, `EXPIRED`, `DECRYPTION_FAILED`

### 5. Auth Service Module (`backend/auth-service`)

Secondary authentication step simulating real-world credential verification.

| Class | Role |
|-------|------|
| `OtpGenerator` | Generates 6-digit OTP using `SecureRandom`. Masked in logs (first 2 digits only) |
| `CredentialVerifier` | Verifies issuer credentials. **Always returns true in demo** |
| `SecondaryAuthService` | Listens for `VcnDecryptedEvent`. Checks validation passed, optionally generates OTP (configurable via `vcn.auth.otp-required`), verifies credentials, publishes `AuthCompletedEvent` |

**Configuration:**
- `vcn.auth.otp-required`: Enable/disable OTP step (default: `false`)

### 6. System of Record Module (`backend/system-of-record`)

Persists authorized transactions to the H2 in-memory database.

| Class | Role |
|-------|------|
| `Transaction` (entity) | JPA entity: transactionId, maskedCardNumber, amount, supplier, issuer, status. Auto-timestamps via `@PrePersist`/`@PreUpdate` |
| `Receivable` (entity) | JPA entity: invoiceId, customerName, supplierName, amountDue, status |
| `CreditLine` (entity) | JPA entity: customerName, totalCredit, availableCredit |
| `TransactionRepository` | Spring Data JPA repository |
| `DataInitializer` | `CommandLineRunner` that seeds demo data: 2 receivables (ABZ Airways $5K, XYZ Hotels $2.5K) and 1 credit line (TravelMania $100K) |
| `SystemOfRecordService` | Listens for `AuthCompletedEvent`. Creates `Transaction` with masked card number. Status: AUTHORIZED (success) or FAILED (auth failure) |

**Security:** Full card numbers are never stored. Only masked values (`****XXXX`) are persisted.

### 7. Gateway Module (`backend/gateway`)

Entry point that ties all modules together. Provides REST API and WebSocket broadcasting.

| Class | Role |
|-------|------|
| `GatewayApplication` | Spring Boot entry point. `@SpringBootApplication(scanBasePackages = "com.vcnparser")` with `@EntityScan` and `@EnableJpaRepositories` for cross-module scanning |
| `PaymentController` | REST endpoints: `POST /api/payments/simulate`, `GET /api/transactions`, `GET /api/workflow/{id}` |
| `WorkflowBroadcaster` | Listens for all pipeline events. Broadcasts `WorkflowStatus` to `/topic/workflow` and `/topic/workflow/{txnId}` via STOMP |
| `WorkflowDetailStore` | Captures full pipeline details per transaction (email body, parsed data, decrypted/masked VCN, auth result). Exposed via `/api/workflow/{id}` |
| `WebSocketConfig` | STOMP endpoint at `/ws/workflow`, message broker at `/topic` |
| `CorsConfig` | CORS configuration allowing cross-origin requests for `/api/**` |

**Configuration** (`application.yml`):
- Server port: `8080`
- Database: `jdbc:h2:mem:vcndb` (in-memory, create-drop)
- H2 Console: enabled at `/h2-console`
- Logging: `DEBUG` for `com.vcnparser`

## Frontend Components

| Component | Description |
|-----------|-------------|
| `Dashboard` | Main layout: entity cards, payment trigger, workflow graph, email preview, VCN details, transaction log |
| `EntityCards` | Displays 5 B2B ecosystem actors with roles |
| `PaymentTrigger` | 2 preset payment options with radio buttons, triggers POST /api/payments/simulate |
| `WorkflowGraph` | Animated 4-stage pipeline with real-time WebSocket updates (pending/running/done) |
| `EmailPreview` | Dark terminal-style display of the Mastercard VCN email (header + body) |
| `VcnDetailPanel` | Shows encrypted data, decrypted/masked data with eye toggle to reveal full card number/CVV, validation checks, auth status |
| `TransactionLog` | Auto-refreshing table of all transactions (polls every 2s) |

## Design Patterns

- **Strategy Pattern**: Email providers (Mock/IMAP/GraphAPI) and parsers (Body/PDF/CSV)
- **Event-Driven**: Spring Application Events for loose coupling between pipeline stages
- **Observer Pattern**: WebSocket broadcasting workflow updates to connected clients
- **Record Types**: Immutable data transfer objects for type safety across modules

## Demo Notes

- Email encryption uses Base64 encoding (`ENC[base64data]`) to simulate real encryption
- `CredentialVerifier` always returns true (stub for demo)
- H2 is in-memory -- data resets on backend restart
- Two demo payment presets: ABZ Airways ($5,000) and XYZ Hotels ($2,500)
- VCN card number and CVV can be revealed/hidden via eye icon in the UI
