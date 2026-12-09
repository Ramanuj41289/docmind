# DocMind System Design

**DocMind** is a multi-tenant, Spring AI + React RAG (Retrieval-Augmented Generation) platform with 3-stage security guardrails, conversation context management, MCP (Model Context Protocol) tool exposure, and A2A (Agent-to-Agent) orchestration.

---

## 1. High-Level Architecture

```mermaid
flowchart LR
    User["React + Vite + Tailwind UI"] -->|"HTTP / SSE / ?share="| Nginx["Nginx Reverse Proxy (:80)"]
    Agent["External MCP / A2A Client"] -->|"/mcp, /.well-known/agent.json, /api/v1/a2a/tasks"| Nginx
    Nginx -->|"proxy_pass :8081"| API["Spring Boot 4.1.2 + Spring AI 2.1.0"]

    subgraph Backend["Backend Core (Java 25)"]
        Sec["SecurityConfig + JwtAuthenticationFilter"]
        Ctrl["Controllers (Auth, Document, Chat, Shared, Admin, A2A)"]
        MCP["DocMindMcpTools (4 MCP @Tools)"]
        Guard["GuardrailService (3-Stage)"]
        Rag["RagService + ConversationService"]
        Ingest["DocumentParserService + DocumentIngestionService"]
    end

    API --> PG[("PostgreSQL 16 + pgvector\nJPA Tables + Vector Stores")]
    Rag -->|"Chat + Query Embedding"| LLM["LLM Provider\n(OpenAI GPT-4o-mini / AWS Bedrock Nova + Titan)"]
    Ingest -->|"Chunk Embeddings"| LLM
```

---

## 2. Core Component Breakdown

| Layer | Key Classes | Responsibility |
| :--- | :--- | :--- |
| **API & Security** | `AuthController`, `SecurityConfig`, `JwtAuthenticationFilter`, `JwtService`, `AdminBootstrap`, `CorsConfig` | Stateless JWT authentication, BCrypt password hashing, RBAC (`USER` / `ADMIN`), public allowlist (`/api/v1/auth/**`, `/api/v1/shared/**`, `/.well-known/agent.json`, `/v3/api-docs/**`, `/swagger-ui/**`). |
| **Document Pipeline** | `DocumentController`, `DocumentParserService`, `DocumentIngestionService`, `DocumentMetadataService`, `DocumentMetadataPersistenceService` | Multi-format ingestion (PDF, DOCX, MD, TXT, CSV), chunking, embedding generation, metadata persistence, and vector indexing/deletion. |
| **RAG & Memory** | `ChatController`, `RagService`, `JpaChatMemory`, `ConversationService`, `ConversationHistoryWriter`, `SharedChatController` | Sync and reactive SSE (`Flux<String>`) Q&A, metadata-filtered vector retrieval, source citations, conversation compacting, document context switching, and read-only shared links. |
| **AI Guardrails** | `GuardrailService`, `GuardrailViolationException`, `GlobalExceptionHandler` | Input prompt-injection and length blocking (`400`), input/output PII & API-key redaction, document-scoped empty-context refusal, and MCP tool allowlist enforcement (`app.mcp.allowed-tools`). |
| **MCP & A2A** | `DocMindMcpTools`, `McpServerConfig`, `A2aController`, `A2aOrchestratorService`, `A2aTaskRequest`, `A2aTaskResponse` | Exposes 4 MCP tools (`list_documents`, `search_documents`, `ask_docmind`, `compact_conversation`) over `/mcp`, A2A Agent Card (`/.well-known/agent.json`), and A2A task execution (`/api/v1/a2a/tasks`). |

---

## 3. Data & Storage Design (PostgreSQL + `pgvector`)

```mermaid
erDiagram
    User ||--o{ DocumentMetadata : owns
    User ||--o{ Conversation : owns
    Conversation ||--o{ ChatMessage : contains
    Conversation ||--o| SharedConversation : shares

    User {
        Long id
        String username
        Role role
    }
    DocumentMetadata {
        Long id
        String filename
        DocumentStatus status
    }
    Conversation {
        String id
        String activeDocumentId
        String compactedSummary
        Long compactedUpToMessageId
    }
    ChatMessage {
        Long id
        MessageType messageType
        String content
        String citationsJson
    }
    SharedConversation {
        Long id
        String shareToken
    }
```

### Vector Store Isolation
- **`vector_store`** (`1536` dimensions) — used by the `gpt` profile (`text-embedding-3-small`).
- **`vector_store_bedrock`** (`1024` dimensions) — used by the `bedrock` profile (`amazon.titan-embed-text-v2:0`).
- Every embedded chunk stores metadata (`userId`, `documentId`, filename, page/chunk index) so `PgVectorStore` queries enforce per-user and optional per-document isolation via `FilterExpressionBuilder`.

---

## 4. End-to-End Request Flows

### A. Document Ingestion Flow
1. Authenticated user uploads a file via `DocumentController`.
2. `DocumentParserService` extracts text into Spring AI `Document` objects.
3. `DocumentIngestionService` chunks the content, attaches `userId` and `documentId` metadata, computes embeddings, and writes vectors to `PgVectorStore`.
4. `DocumentMetadataPersistenceService` updates `DocumentMetadata.status` to `COMPLETED` (or `FAILED` on parser/provider errors).

### B. Grounded RAG Q&A & 3-Stage Guardrails

```mermaid
sequenceDiagram
    participant C as Client
    participant R as RagService
    participant G as GuardrailService
    participant V as PgVectorStore
    participant M as JpaChatMemory
    participant L as ChatClient (LLM)

    C->>R: askQuestion / streamQuestionAnswer
    R->>G: Stage 1: validateAndSanitizeInput()
    Note over G: Blocks prompt injection & oversized input; redacts PII/secrets
    R->>V: similaritySearch(query + userId + activeDocumentId filter)
    V-->>R: Top-K relevant chunks
    alt Document-scoped & chunks empty
        R-->>C: Stage 2: Deterministic empty-context refusal
    else Chunks found
        R->>M: Load recent messages + compactedSummary
        R->>L: Prompt (system + summary + memory + chunks + question)
        L-->>R: Answer / Token stream
        R->>G: Stage 3: sanitizeOutput()
        R-->>C: Answer + CitationDto list
    end
```

### C. Context Optimization & Read-Only Sharing
- **Compacting (`ConversationService.compactConversation`):** Keeps the most recent `10` messages verbatim (`app.chat.compact-keep-recent-messages: 10`), summarizes older messages into `Conversation.compactedSummary`, and tracks `compactedUpToMessageId`.
- **Sharing (`SharedChatController`):** Generates a unique `shareToken` in `SharedConversation`. `GET /api/v1/shared/{shareToken}` returns `SharedChatViewDto` for unauthenticated read-only viewing (`?share=<token>`).

---

## 5. Agentic Protocols (MCP & A2A)
- **MCP Server (`/mcp`):** Backed by `spring-ai-starter-mcp-server-webmvc` and `DocMindMcpTools`, exposing `list_documents`, `search_documents`, `ask_docmind`, and `compact_conversation`.
- **Remote MCP Client:** Configured via `spring-ai-starter-mcp-client` (`enabled: false` by default).
- **A2A Protocol:**
  - `GET /.well-known/agent.json` — Public Agent Card advertising endpoints, capabilities, skills, and bearer auth.
  - `POST /api/v1/a2a/tasks` — Authenticated task dispatch via `A2aOrchestratorService`.
- **Agent Skill:** Documented in `skills/docmind-assistant/SKILL.md`.

---

## 6. Deployment Topology (`dev` vs `prod`)

| Environment | Profiles | Frontend | Backend | Database | AI Provider |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Local Dev** | `dev,gpt` | Vite (`:5173`) | Spring Boot (`:8081`) | Docker `pgvector` (`:5434`) | OpenAI (`gpt-4o-mini`, `text-embedding-3-small`) |
| **AWS Prod** | `prod` (`bedrock`) | Nginx serving `dist/` (`:80`) | Docker `docmind-backend` (`:8081`) | AWS RDS PostgreSQL (`docmind-db`) | AWS Bedrock (`amazon.nova-micro-v1:0`, `amazon.titan-embed-text-v2:0`) |

---

## 7. Design Decisions & Future Roadmap
- **Single-DB Relational + Vector (`pgvector`):** Avoids operating a separate vector database and keeps relational ownership and vector chunks in one PostgreSQL instance; profile-specific tables isolate `1536`-dim vs `1024`-dim embeddings.
- **Stateless JWT + Metadata Filtering:** Keeps backend instances stateless while enforcing multi-tenant isolation at both REST and vector-retrieval layers.
- **Planned Enhancements (Milestones A–F):** Multi-LLM dynamic routing + Resilience4j retries + Structured Outputs, Hybrid Search (BM25 + RRF) + Reranking + Query Rewriting, Actuator/Prometheus/OpenTelemetry + Redis semantic caching, LangChain4j/LangGraph4j HITL workflows, Golden RAG/Agent evals + CI gates, and Kubernetes LLMOps.
