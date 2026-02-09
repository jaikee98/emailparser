# Solution Architecture Plan: Automated B2B VCN Email Parsing & Authorization

## Replacing Billtrust Email Parser with an In-House Solution

---

## 1. Executive Summary

Build a secure, automated pipeline that replaces the expensive Billtrust email-parsing service. The system monitors incoming issuer-bank acknowledgment emails, extracts encrypted Mastercard Virtual Card Numbers (VCN), decrypts and validates them, and triggers authorization — achieving fully "submerged" (zero-touch) B2B payment reconciliation.

---

## 2. High-Level Architecture

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                          DEMO UI (React + TypeScript)                        │
│  [B2B Customer] → [Network (MC)] → [Issuer Bank] → Sends Email → Pipeline   │
│  Live workflow visualization  ·  Trigger simulated payments  ·  Status board │
└──────────────────────────────┬───────────────────────────────────────────────┘
                               │ REST / WebSocket
┌──────────────────────────────▼───────────────────────────────────────────────┐
│                        API GATEWAY / BFF (Spring Boot)                        │
│         Routes requests  ·  Auth  ·  WebSocket push to UI                    │
└──────┬──────────┬───────────┬──────────────┬────────────────┬────────────────┘
       │          │           │              │                │
       ▼          ▼           ▼              ▼                ▼
┌──────────┐ ┌──────────┐ ┌───────────┐ ┌──────────────┐ ┌──────────────────┐
│  Email   │ │ Parsing  │ │ Decrypt & │ │  Secondary   │ │   System of      │
│ Ingestion│→│  Engine  │→│ Validate  │→│  Auth (OTP)  │→│   Record (SoR)   │
│ Service  │ │ Service  │ │  Service  │ │  Service     │ │   (In-Memory DB) │
└──────────┘ └──────────┘ └───────────┘ └──────────────┘ └──────────────────┘
     ▲                                                           │
     │              Event Bus (Spring Application Events /       │
     │              or Kafka-lite for future scaling)             │
     └───────────────────────────────────────────────────────────┘
```

---

## 3. Technology Stack

| Layer               | Technology                        | Rationale                                                |
|---------------------|-----------------------------------|----------------------------------------------------------|
| **Frontend UI**     | React 18 + TypeScript + Vite      | Requested; fast dev cycle; strong typing                  |
| **UI Styling**      | Tailwind CSS                      | Rapid prototyping, clean demo visuals                    |
| **UI State/Comms**  | React Query + WebSocket (SockJS/STOMP) | Real-time workflow visualization               |
| **Backend Services**| Java 17+ / Spring Boot 3.x        | Requested; enterprise-grade, microservice-ready          |
| **Email Ingestion** | Jakarta Mail (javax.mail) + IMAP/POP3 or Microsoft Graph API / Gmail API | Programmatic mailbox access |
| **Parsing**         | Apache Tika (attachments) + regex/template engine (body) | Handles PDF, CSV, HTML email bodies |
| **Encryption**      | Java Cryptography Architecture (JCA) — AES-256 / RSA | PCI-aligned decryption            |
| **In-Memory DB**    | H2 Database (embedded)            | Demo-grade system of record; swappable for Postgres      |
| **Build**           | Gradle (multi-module)             | Modern Java build; supports mono-repo microservices      |
| **Containerization**| Docker + Docker Compose            | One-command local stack for demo                         |
| **Testing**         | JUnit 5, Mockito, React Testing Library, Playwright (E2E) | Full coverage              |

---

## 4. Project Structure (Mono-Repo, Multi-Module)

```
emailparser/
├── frontend/                         # React + TypeScript UI
│   ├── src/
│   │   ├── components/
│   │   │   ├── Dashboard.tsx         # Main workflow visualization
│   │   │   ├── PaymentTrigger.tsx    # Simulate B2B payment
│   │   │   ├── WorkflowGraph.tsx     # Animated pipeline view
│   │   │   ├── EntityCards.tsx       # Customer, Supplier, Issuer cards
│   │   │   └── TransactionLog.tsx    # Real-time transaction log
│   │   ├── hooks/
│   │   ├── services/                 # API + WebSocket clients
│   │   ├── types/                    # TypeScript interfaces
│   │   └── App.tsx
│   ├── package.json
│   ├── tsconfig.json
│   └── vite.config.ts
│
├── backend/                          # Spring Boot (Gradle multi-module)
│   ├── build.gradle                  # Root build
│   ├── settings.gradle
│   │
│   ├── gateway/                      # API Gateway / BFF module
│   │   └── src/main/java/.../gateway/
│   │       ├── GatewayApplication.java
│   │       ├── controller/
│   │       │   ├── PaymentController.java      # REST endpoints
│   │       │   └── WebSocketController.java    # STOMP push
│   │       └── config/
│   │
│   ├── email-ingestion/              # Email Ingestion Service module
│   │   └── src/main/java/.../email/
│   │       ├── EmailIngestionService.java
│   │       ├── provider/
│   │       │   ├── ImapEmailProvider.java       # IMAP/POP3
│   │       │   ├── GraphApiEmailProvider.java   # MS Graph
│   │       │   └── GmailApiEmailProvider.java   # Gmail API
│   │       ├── model/
│   │       │   └── IngestedEmail.java
│   │       └── config/
│   │
│   ├── parsing-engine/               # Parsing Engine module
│   │   └── src/main/java/.../parsing/
│   │       ├── ParsingEngineService.java
│   │       ├── strategy/
│   │       │   ├── EmailBodyParser.java         # HTML/text body
│   │       │   ├── PdfAttachmentParser.java     # PDF via Tika
│   │       │   ├── CsvAttachmentParser.java     # CSV attachments
│   │       │   └── ParserStrategy.java          # Strategy interface
│   │       ├── extractor/
│   │       │   └── VcnPatternExtractor.java     # Regex + templates
│   │       └── model/
│   │           └── ParsedVcnData.java           # VCN, expiry, CVC
│   │
│   ├── decryption-service/           # Decryption & Validation module
│   │   └── src/main/java/.../decrypt/
│   │       ├── DecryptionService.java
│   │       ├── validator/
│   │       │   ├── AmountValidator.java         # Restricted amount
│   │       │   └── SupplierValidator.java       # Specific supplier
│   │       ├── crypto/
│   │       │   └── VcnDecryptor.java            # AES/RSA decryption
│   │       └── model/
│   │           └── DecryptedVcnPayload.java
│   │
│   ├── auth-service/                 # Secondary Authentication module
│   │   └── src/main/java/.../auth/
│   │       ├── SecondaryAuthService.java
│   │       ├── otp/
│   │       │   └── OtpGenerator.java            # OTP workflow
│   │       └── credential/
│   │           └── CredentialVerifier.java
│   │
│   ├── system-of-record/             # SoR module (in-memory DB)
│   │   └── src/main/java/.../sor/
│   │       ├── SystemOfRecordService.java
│   │       ├── repository/
│   │       │   ├── TransactionRepository.java
│   │       │   └── ReceivableRepository.java
│   │       ├── entity/
│   │       │   ├── Transaction.java
│   │       │   ├── Receivable.java
│   │       │   └── CreditLine.java
│   │       └── config/
│   │           └── H2Config.java
│   │
│   └── common/                       # Shared models, utils, events
│       └── src/main/java/.../common/
│           ├── event/
│           │   ├── EmailReceivedEvent.java
│           │   ├── VcnParsedEvent.java
│           │   ├── VcnDecryptedEvent.java
│           │   ├── AuthCompletedEvent.java
│           │   └── PaymentReconciled Event.java
│           ├── model/
│           │   └── WorkflowStatus.java
│           └── exception/
│
├── docker-compose.yml                # Full stack orchestration
├── Dockerfile.backend
├── Dockerfile.frontend
├── .gitignore
├── README.md
└── PLAN.md                           # This file
```

---

## 5. Detailed Component Design

### 5.1 Demo UI (React + TypeScript)

**Purpose**: Visual dashboard to trigger simulated B2B payments and observe the full pipeline in real-time.

**Key Screens**:

1. **Entity Overview**: Cards showing the B2B ecosystem actors:
   - **Retail Customer** (end-user booking via TravelMania)
   - **B2B Customer** (TravelMania — the travel agency)
   - **Service Providers** (ABZ Airways, XYZ Hotels)
   - **Network** (Mastercard)
   - **Issuer** (ABC Credit Union)

2. **Payment Trigger Panel**: Button to simulate a payment flow. User selects customer, supplier, amount — system generates a mock issuer email.

3. **Workflow Graph**: Animated directed graph showing each pipeline stage with status indicators (pending → processing → complete). Powered by WebSocket events from the backend.

4. **Transaction Log**: Scrollable table of all processed transactions with status, timestamps, VCN (masked), amount, and supplier.

**Communication**:
- REST API calls to trigger payments and fetch data
- WebSocket (STOMP over SockJS) for real-time workflow stage updates

---

### 5.2 Email Ingestion Service

**Purpose**: Programmatically connect to a mailbox (or receive simulated emails) and extract raw email content + metadata.

**Design**:
```
                   ┌─────────────────────┐
                   │  EmailProvider       │ ← Strategy Pattern
                   │  (interface)         │
                   └──────┬──────────────┘
                ┌─────────┼──────────┐
                ▼         ▼          ▼
          ┌─────────┐ ┌────────┐ ┌────────┐
          │  IMAP   │ │ Graph  │ │ Gmail  │
          │ Provider│ │ API    │ │  API   │
          └─────────┘ └────────┘ └────────┘
```

- **For Demo**: A `MockEmailProvider` that accepts a REST payload and generates an `IngestedEmail` object. This simulates the issuer bank sending an email.
- **For Production**: IMAP polling or push-based webhooks via Microsoft Graph API / Gmail API.
- **Output**: `IngestedEmail` (sender, subject, timestamp, body HTML/text, list of attachments as byte arrays with MIME types).
- **Event Published**: `EmailReceivedEvent`

---

### 5.3 Parsing Engine

**Purpose**: Extract encrypted VCN data (16-digit card number, expiry date, CVC) from email body or attachments.

**Design** — Strategy Pattern for multiple formats:

| Parser Strategy         | Input               | Technique                                      |
|-------------------------|----------------------|------------------------------------------------|
| `EmailBodyParser`       | HTML / plain text    | Regex patterns for 16-digit sequences, expiry (MM/YY), 3-digit CVC |
| `PdfAttachmentParser`   | PDF byte[]           | Apache Tika to extract text, then same regex   |
| `CsvAttachmentParser`   | CSV byte[]           | Column-name matching (e.g., "Card Number", "Expiry") |

**Flow**:
1. Receive `IngestedEmail`
2. Run body parser first (most common case)
3. If no VCN found, iterate attachment parsers
4. Normalize extracted data into `ParsedVcnData` (encrypted VCN string, expiry, CVC, issuer reference)
5. Publish `VcnParsedEvent`

**Extensibility**: New parsers (e.g., Excel, XML) are added by implementing `ParserStrategy` interface.

---

### 5.4 Decryption & Validation Service

**Purpose**: Decrypt the extracted VCN and validate it against business rules.

**Flow**:
1. Receive `ParsedVcnData`
2. Decrypt using the appropriate key (AES-256-GCM or RSA, depending on issuer's scheme)
3. Validate:
   - **Amount Check**: Does the VCN's restricted amount match the expected invoice amount?
   - **Supplier Check**: Is the VCN locked to the correct supplier/merchant ID?
   - **Expiry Check**: Is the VCN still valid?
4. Output: `DecryptedVcnPayload` with cleartext card number (held only in memory, never persisted), validation result, and metadata
5. Publish `VcnDecryptedEvent`

**Security**:
- Keys loaded from a secure vault (for demo: environment variables or a config file; for production: AWS KMS / HashiCorp Vault)
- Decrypted VCN is never written to disk or logs
- All processing in memory; objects zeroed after use

---

### 5.5 Secondary Authentication Service

**Purpose**: Handle OTP generation/verification or credential checks when the issuer requires additional authentication.

**Flow**:
1. Receive `VcnDecryptedEvent`
2. Check if secondary auth is required (configurable per issuer)
3. If required:
   - Generate OTP and send via configured channel (email/SMS mock for demo)
   - Wait for verification callback
4. If not required: pass through
5. Publish `AuthCompletedEvent`

**For Demo**: A mock that auto-verifies after a configurable delay to show the step in the workflow.

---

### 5.6 System of Record (SoR)

**Purpose**: Record the authorized transaction, close open receivables, update credit lines.

**Design**:
- **H2 in-memory database** with JPA/Hibernate entities
- **Entities**:
  - `Transaction`: txn ID, VCN (masked), amount, supplier, status, timestamps
  - `Receivable`: invoice ID, customer, amount due, status (open/closed)
  - `CreditLine`: customer ID, available credit, total credit

**Flow**:
1. Receive `AuthCompletedEvent`
2. Create `Transaction` record with status=AUTHORIZED
3. Match to open `Receivable` by supplier + amount
4. Mark `Receivable` as CLOSED
5. Update `CreditLine` for the B2B customer
6. Publish `PaymentReconciledEvent`

---

### 5.7 API Gateway / BFF

**Purpose**: Single entry point for the React UI; orchestrates demo triggers; pushes real-time updates.

**Endpoints**:

| Method | Path                        | Description                             |
|--------|-----------------------------|-----------------------------------------|
| POST   | `/api/payments/simulate`    | Trigger a simulated B2B payment flow    |
| GET    | `/api/transactions`         | List all processed transactions         |
| GET    | `/api/receivables`          | List open/closed receivables            |
| GET    | `/api/workflow/{txnId}`     | Get workflow status for a transaction   |
| WS     | `/ws/workflow`              | STOMP endpoint for real-time updates    |

---

## 6. Core Process Flow (Step-by-Step)

```
Step 1: TRIGGER
  └─ UI: User clicks "Simulate Payment" for TravelMania → ABZ Airways, $5,000
  └─ Backend generates a mock issuer email with encrypted VCN

Step 2: INGEST
  └─ EmailIngestionService receives the email
  └─ Extracts: sender, subject, body, attachments
  └─ Publishes EmailReceivedEvent
  └─ UI: "Email Received" node lights up green

Step 3: PARSE
  └─ ParsingEngine receives the event
  └─ Tries EmailBodyParser → finds encrypted 16-digit VCN + expiry + CVC
  └─ (If not in body, tries PdfAttachmentParser, CsvAttachmentParser)
  └─ Publishes VcnParsedEvent
  └─ UI: "VCN Extracted" node lights up green

Step 4: DECRYPT & VALIDATE
  └─ DecryptionService receives VcnParsedEvent
  └─ Decrypts VCN using issuer-specific key
  └─ Validates: amount=$5,000 ✓, supplier=ABZ Airways ✓, not expired ✓
  └─ Publishes VcnDecryptedEvent
  └─ UI: "Decrypted & Validated" node lights up green

Step 5: SECONDARY AUTH (conditional)
  └─ SecondaryAuthService checks if OTP required for this issuer
  └─ If yes: generates OTP, mock-verifies, publishes AuthCompletedEvent
  └─ If no: passes through, publishes AuthCompletedEvent
  └─ UI: "Authenticated" node lights up green

Step 6: AUTHORIZE & RECONCILE
  └─ SystemOfRecordService receives AuthCompletedEvent
  └─ Creates Transaction (AUTHORIZED)
  └─ Matches and closes Receivable #INV-2024-0042
  └─ Updates TravelMania credit line
  └─ Publishes PaymentReconciledEvent
  └─ UI: "Payment Reconciled" node lights up green ✅

Step 7: COMPLETE
  └─ UI: Full pipeline shows green. Transaction appears in log.
  └─ Zero human intervention. Submerged payment achieved.
```

---

## 7. Security & Compliance

| Concern              | Approach                                                                                  |
|----------------------|-------------------------------------------------------------------------------------------|
| **PCI DSS**          | VCNs are single-use; decrypted values held only in memory, never persisted or logged      |
| **Encryption at Rest** | H2 demo DB is ephemeral; production would use encrypted volumes                        |
| **Encryption in Transit** | All inter-service communication over TLS; WebSocket over WSS                        |
| **Key Management**   | Demo: env vars. Production: AWS KMS / HashiCorp Vault                                     |
| **Access Control**   | Spring Security with role-based access; API key for service-to-service                    |
| **Audit Trail**      | Every workflow event logged with timestamps (VCN values masked in logs)                   |
| **Input Validation** | All email content sanitized before parsing; regex patterns bounded to prevent ReDoS       |

---

## 8. Implementation Plan (Phases)

### Phase 1: Project Scaffolding & Foundation
- [ ] Initialize Gradle multi-module project (backend)
- [ ] Initialize React + TypeScript + Vite project (frontend)
- [ ] Set up Docker Compose for local development
- [ ] Configure Spring Boot parent with shared dependencies
- [ ] Set up common module (events, models, exceptions)
- [ ] Create `.gitignore`, `README.md`

### Phase 2: Backend Core Pipeline
- [ ] Implement `email-ingestion` module with `MockEmailProvider`
- [ ] Implement `parsing-engine` module with `EmailBodyParser`
- [ ] Implement `decryption-service` module with mock AES decryption
- [ ] Implement `auth-service` module with mock OTP flow
- [ ] Implement `system-of-record` module with H2 + JPA entities
- [ ] Wire modules together via Spring Application Events
- [ ] Implement `gateway` module with REST endpoints

### Phase 3: Frontend Demo UI
- [ ] Build entity overview cards (Customer, Supplier, Network, Issuer)
- [ ] Build payment trigger panel
- [ ] Integrate WebSocket for real-time workflow visualization
- [ ] Build animated workflow graph component
- [ ] Build transaction log table

### Phase 4: Parsing Enhancements
- [ ] Add `PdfAttachmentParser` (Apache Tika)
- [ ] Add `CsvAttachmentParser`
- [ ] Add parser auto-detection and fallback chain
- [ ] Handle edge cases (multiple VCNs, malformed emails)

### Phase 5: Production Hardening (Future)
- [ ] Integrate real IMAP / Microsoft Graph API / Gmail API providers
- [ ] Integrate real encryption key management (KMS/Vault)
- [ ] Add comprehensive error handling and dead-letter queues
- [ ] Add monitoring, alerting, and health checks
- [ ] Replace H2 with PostgreSQL
- [ ] Replace Spring Events with Kafka for scalability
- [ ] Load testing and performance tuning

---

## 9. Key Design Decisions

| Decision                          | Choice                  | Reasoning                                                  |
|-----------------------------------|-------------------------|------------------------------------------------------------|
| Mono-repo vs Poly-repo            | Mono-repo               | Single demo project; simpler for initial development       |
| Communication between services    | Spring Application Events | Lightweight for demo; easily swappable for Kafka         |
| Parser architecture               | Strategy Pattern        | Open/closed principle; easy to add new format parsers      |
| Email provider architecture       | Strategy Pattern        | Swap between mock/IMAP/Graph API without code changes      |
| Database for demo                 | H2 in-memory            | Zero setup; sufficient for demo; swappable for Postgres    |
| Real-time UI updates              | WebSocket (STOMP)       | Low latency; bidirectional; well-supported by Spring       |
| Build tool                        | Gradle                  | Better multi-module support than Maven; Kotlin DSL option  |

---

## 10. Sample Data Model

### Mock Issuer Email (simulated)

```
From: notifications@abccreditunion.com
Subject: Virtual Card Payment Notification - TravelMania #TXN-20240115-001
Date: 2024-01-15T10:30:00Z

Dear Merchant,

A virtual card payment has been initiated:

  Transaction Reference: TXN-20240115-001
  Cardholder: TravelMania Inc.
  Supplier: ABZ Airways
  Amount: $5,000.00

  Encrypted Card Details:
  Card Number: ENC[aGVsbG8gd29ybGQgdGhpcyBpcyBhIHRlc3Q=...]
  Expiry: ENC[MDEvMjY=]
  CVC: ENC[MTIz]

Please process this payment within 48 hours.

Regards,
ABC Credit Union - Virtual Card Services
```

### ParsedVcnData

```java
public record ParsedVcnData(
    String transactionRef,
    String encryptedCardNumber,
    String encryptedExpiry,
    String encryptedCvc,
    String issuer,
    String supplier,
    BigDecimal amount,
    Instant emailTimestamp
) {}
```

### DecryptedVcnPayload

```java
public record DecryptedVcnPayload(
    String transactionRef,
    String cardNumber,        // 16-digit cleartext (in-memory only)
    String expiry,            // MM/YY
    String cvc,               // 3 digits
    String supplier,
    BigDecimal amount,
    boolean amountValid,
    boolean supplierValid,
    boolean notExpired,
    ValidationResult overallResult
) {}
```

---

## 11. Estimated Effort

| Phase                        | Duration   |
|------------------------------|------------|
| Phase 1: Scaffolding         | ~2 days    |
| Phase 2: Backend Pipeline    | ~5-7 days  |
| Phase 3: Frontend UI         | ~4-5 days  |
| Phase 4: Parsing Enhancements| ~2-3 days  |
| **Total (Demo-Ready)**       | **~2-3 weeks** |
| Phase 5: Production Hardening| Ongoing    |

---

## 12. Risks & Mitigations

| Risk                                        | Mitigation                                                    |
|---------------------------------------------|---------------------------------------------------------------|
| Unknown email formats from issuers          | Strategy pattern allows adding parsers incrementally           |
| VCN location varies (body vs attachment)    | Parser chain tries body first, then all attachment parsers     |
| Encryption scheme varies by issuer          | Decryption service is configurable per issuer                  |
| Real mailbox integration complexity         | Start with mock; provider abstraction makes swap painless      |
| PCI compliance concerns                     | VCNs are single-use; decrypted data never persisted            |

---

## 13. Success Criteria

1. **Demo**: Clicking "Simulate Payment" in the UI triggers the full pipeline and shows each step completing in real-time
2. **Parsing**: Successfully extracts VCN from both email body and PDF attachment formats
3. **Zero Touch**: No human intervention required from email receipt to payment reconciliation
4. **Cost**: Eliminates Billtrust licensing costs by running entirely in-house
5. **Extensibility**: Adding a new email format parser requires only implementing one interface
