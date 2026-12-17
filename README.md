# DocMind — AI Document Intelligence, Agentic RAG, MCP & A2A Platform

[![DocMind CI](https://github.com/Ramanuj41289/docmind/actions/workflows/ci.yml/badge.svg)](https://github.com/Ramanuj41289/docmind/actions/workflows/ci.yml)
![Java 25](https://img.shields.io/badge/Java-25-orange)
![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen)
![Spring AI 2.1](https://img.shields.io/badge/Spring%20AI-2.1.0-brightgreen)

![DocMind demo: upload a document, ask a question, get a grounded answer with citations](docs/images/demo.gif)

| Grounded answer with citations | Off-topic question refused | Swagger API |
| :---: | :---: | :---: |
| ![Answer with citations](docs/images/answer-citations.png) | ![Refusal](docs/images/refusal.png) | ![Swagger](docs/images/swagger.png) |

DocMind is a full-stack enterprise document intelligence and conversational RAG platform built with **Java 25**, **Spring Boot 4.2.0**, **Spring AI 2.1.0**, **PostgreSQL (`pgvector`)**, and **React + TypeScript**. It runs against **OpenAI**, **Groq**, **Gemini** or a local **Ollama** model in development, and **AWS Bedrock** in production (`prod` → `bedrock`), and exposes **MCP**, **A2A**, and an **Agent Skill** alongside layered AI guardrails.

---

## Key Features

- **Multi-Provider AI Abstraction:** Uses Spring AI `ChatClient` and `EmbeddingModel` to run against **OpenAI** (`dev,gpt`), **Groq**, **Gemini** and **Ollama** (OpenAI-compatible endpoints), or **AWS Bedrock** (`prod` → `bedrock-converse` with `amazon.nova-micro-v1:0` and `amazon.titan-embed-text-v2:0`).
- **User-Scoped Vector RAG & Streaming:** Document ingestion (PDF, Word, Markdown, TXT, CSV) into PostgreSQL `pgvector` (HNSW cosine index) with SSE token streaming (`/api/v1/chat/stream`), non-streaming Q&A (`/api/v1/chat/query`), and semantic chunk search (`/api/v1/chat/search/similarity`).
- **Adaptive Chunking:** Documents up to 8,000 tokens use 700-token chunks; longer documents use 350-token chunks with an 80-token overlap within each page, sending about half as many context tokens per question. The strategy used is recorded per document (`chunkStrategy`).
- **Conversation & Context Intelligence:**
  - **Context Preservation & Switching:** Persists `activeDocumentId` on each `Conversation` and supports mid-conversation scope switching (`PATCH /api/v1/chat/conversations/{conversationId}/context`).
  - **Persisted Citations:** Stores retrieved chunk citations in `chat_messages.citations_json` so reloading a conversation restores full source evidence.
  - **Conversation Compacting:** Summarizes older turns while keeping the latest 10 messages (`app.chat.compact-keep-recent-messages: 10`) via `POST /api/v1/chat/conversations/{conversationId}/compact`.
  - **Sharable Read-Only Links:** Creates/revokes token-based share links (`POST/DELETE /api/v1/chat/conversations/{conversationId}/share`) viewable without login at `/?share=<token>` (`GET /api/v1/shared/{shareToken}`).
- **Layered AI Guardrails (`GuardrailService`):**
  1. **Pre-retrieval Input Guardrail:** Enforces `max-question-length`, blocks prompt-injection / prompt-extraction attempts (`400 Bad Request` before any DB/vector/LLM call), and redacts PII & API keys (`[REDACTED_EMAIL]`, `[REDACTED_SSN]`, `[REDACTED_CARD]`, `[REDACTED_KEY]`).
  2. **Retrieval Guardrail:** Refuses questions when no chunks reach `min-similarity-score`, without spending LLM tokens. Each model profile has its own threshold (`0.3` for OpenAI embeddings, `0.5` for Ollama `nomic-embed-text`).
  3. **Output & Tool Guardrail:** Redacts leaked PII/secrets (including phone numbers) in answers and citation snippets (trimmed to 300 characters), and enforces `app.mcp.allowed-tools`.
  4. **Post-generation Grounding Check:** Verifies the answer is supported by the retrieved chunks before returning it; `evalMetadata.hasGrounding` reports the result.
- **Full-Response Semantic Cache:** Redis caches the complete answer, citations and `evalMetadata` included, under keys scoped by prompt version and model.
- **MCP Server & Client:** Exposes 4 allowlisted `@Tool`s (`list_documents`, `search_documents`, `ask_docmind`, `compact_conversation`) over Streamable HTTP at `/mcp` (`spring-ai-starter-mcp-server-webmvc`), plus optional `spring-ai-starter-mcp-client` support.
- **Agent-to-Agent (A2A) Protocol:** Publishes a public Agent Card at `GET /.well-known/agent.json` and executes JWT-authenticated tasks (`document-qa`, `semantic-search`, `conversation-compact`) via `POST /api/v1/a2a/tasks`.
- **Agent Skill Packaging:** Includes [skills/docmind-assistant/SKILL.md](skills/docmind-assistant/SKILL.md) for connecting external coding/AI agents to DocMind's MCP and A2A endpoints.

---

## Architecture

```mermaid
flowchart LR
    UI["React + TypeScript UI (:3000)"] -->|JWT / SSE| API["Spring Boot API (:8081)"]
    Agent["External AI Agent (Skill / MCP / A2A)"] -->|Bearer JWT| API
    API --> Guard["GuardrailService (Input / Retrieval / Output / Grounding)"]
    Guard --> RAG["RagService & ConversationService"]
    RAG --> Cache[("Redis semantic cache")]
    RAG --> PG[("PostgreSQL + pgvector (HNSW)")]
    RAG -->|"dev,gpt"| OpenAI["OpenAI"]
    RAG -->|"dev,groq / gemini / ollama"| Alt["Groq / Gemini / Ollama"]
    RAG -->|"prod (bedrock)"| Bedrock["AWS Bedrock"]
    API -->|/actuator/prometheus| Prom["Prometheus → Grafana"]
```

---

## Tech Stack

- **Backend:** Java 25, Spring Boot `4.2.0`, Spring AI `2.1.0`, Spring Security (Stateless JWT), Spring Data JPA, SpringDoc OpenAPI (`3.3.0`), Resilience4j (LLM retry & rate limiting), LangChain4j + LangGraph4j (audit & HITL workflow). No Lombok: plain Java, so there are no `sun.misc.Unsafe` warnings on Java 25.
- **Database & Vector Store:** PostgreSQL + `pgvector` (HNSW, `COSINE_DISTANCE`), Spring AI JDBC `SessionService`; timestamps stored as UTC (`Instant`)
- **Caching & Observability:** Redis semantic cache (Upstash-compatible over TLS), Spring Boot Actuator, Micrometer → Prometheus → Grafana (data source and dashboards provisioned from `infra/grafana`), optional OpenTelemetry OTLP export to Grafana Cloud
- **Frontend:** React, TypeScript, Vite, Zustand, Tailwind CSS, Axios, `lucide-react`, `react-markdown`
- **Testing:** JUnit 5, Mockito, Spring MockMvc, `@DataJpaTest` + H2, JaCoCo coverage — 429 tests with no live AI calls (`$0.00` spend); GitHub Actions CI on every pull request

---

## Local Development (`dev`)

### Prerequisites
- **Java 25** (or Maven Wrapper `docmind-backend\mvnw.cmd`)
- **Node.js & npm** (for `docmind-frontend`)
- **PostgreSQL with `pgvector`** (configured in `docmind-backend/src/main/resources/application-dev.yml` at `localhost:5434/docmind`)
- **Redis** at `localhost:6379` for the semantic cache (on by default; set `REDIS_CACHE_ENABLED=false` to turn it off, or `REDIS_SSL=false` for a local Redis without TLS)
- **Environment variables:** `OPENAI_API_KEY` (OpenAI), `DB_PASSWORD` (PostgreSQL) and `JWT_SECRET` (token signing). Optional: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `OPENAI_CHAT_MODEL` (default `gpt-4o-mini`), `OPENAI_EMBEDDING_MODEL` (default `text-embedding-3-small`, 1536 dimensions in `vector_store`)

PostgreSQL and Redis can be started from `infra/docker-compose.yml` (see [Docker](#docker) below).

### Alternative chat providers

Besides `gpt`, the backend ships profiles that use local Ollama embeddings (`nomic-embed-text`, 768 dimensions in `vector_store_ollama`):

| Profile | Chat model | Key variable |
| :--- | :--- | :--- |
| `dev,ollama` | `qwen2.5:3b` via Ollama (`OLLAMA_CHAT_MODEL`) | none |
| `dev,groq` | `openai/gpt-oss-20b` (`GROQ_CHAT_MODEL`) | `GROQ_API_KEY` |
| `dev,gemini` | `gemini-3.5-flash-lite` (`GEMINI_CHAT_MODEL`) | `GEMINI_API_KEY` |

Each profile labels its answers and cache keys with its own model (`app.ai.model-version`, e.g. `groq:openai/gpt-oss-20b`).

### 1. Run the Backend
```powershell
cd docmind-backend
.\mvnw.cmd spring-boot:run
```
- API & Swagger UI: `http://localhost:8081/swagger-ui.html`
- A2A Agent Card: `http://localhost:8081/.well-known/agent.json`
- MCP Endpoint: `http://localhost:8081/mcp`

### 2. Run the Frontend
```powershell
cd docmind-frontend
npm install
npm run dev
```
- Web UI: `http://localhost:3000`

---

## Key API Endpoints

| Area | Method & Path | Auth | Purpose |
| :--- | :--- | :--- | :--- |
| Auth | `POST /api/v1/auth/register`, `POST /api/v1/auth/login` | Public | Register & obtain JWT |
| Documents | `POST /api/v1/documents/upload`, `GET /api/v1/documents` | JWT | Upload, index & list docs |
| RAG Chat | `POST /api/v1/chat/query`, `POST /api/v1/chat/stream` | JWT | Grounded Q&A & SSE streaming |
| Context & Compact | `PATCH /api/v1/chat/conversations/{id}/context`, `POST .../compact` | JWT | Switch doc scope & compact history |
| Sharing | `POST/DELETE /api/v1/chat/conversations/{id}/share` | JWT | Create/revoke share link |
| Public Share View | `GET /api/v1/shared/{shareToken}` | Public | Read-only shared conversation |
| A2A | `GET /.well-known/agent.json`, `POST /api/v1/a2a/tasks` | Public / JWT | Agent discovery & task execution |
| MCP | `/mcp` | JWT | Streamable HTTP MCP tool server |

---

## Running Tests & Production Builds

```powershell
# Backend unit, controller, and H2 integration tests ($0.00 live AI cost)
cd docmind-backend
.\mvnw.cmd -B -ntp verify

# Frontend production bundle
cd ..\docmind-frontend
npm run build
```

The RAG eval gate and LLMOps helper script are described in [docmind-backend/README.md](docmind-backend/README.md).

## Production Profile (`prod`)

Activating the `prod` profile (`SPRING_PROFILES_ACTIVE=prod`) automatically enables the `bedrock` profile group (`docmind-backend/src/main/resources/application-bedrock.yml` + `application-prod.yml`), switching chat and embeddings to AWS Bedrock (`amazon.nova-micro-v1:0` and `amazon.titan-embed-text-v2:0`, 1024 dimensions in `vector_store_bedrock`).

Production environment variables:

| Variable | Required | Default / Notes |
| :--- | :--- | :--- |
| `DB_HOST` or `DB_URL` | Yes | No default host; `DB_URL` overrides the whole JDBC URL |
| `DB_PASSWORD`, `JWT_SECRET` | Yes | |
| `APP_CORS_ALLOWED_ORIGIN` | Yes | Frontend origin allowed by CORS |
| `AWS_REGION` | No | `ap-southeast-2` |
| `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` | No | Falls back to the default AWS credentials chain when empty |
| `BEDROCK_CHAT_MODEL`, `BEDROCK_EMBEDDING_MODEL` | No | `amazon.nova-micro-v1:0`, `amazon.titan-embed-text-v2:0` |
| `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_SSL_MODE` | No | `5432`, `docmind`, `postgres`, `require` |
| `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `REDIS_SSL` | No | Redis for the semantic cache; `REDIS_SSL` defaults to `true` |
| `JPA_DDL_AUTO` | No | `update` |

---

## Docker

`infra/docker-compose.yml` defines the `docmind` Compose project (containers, network and labels show as `docmind`, not `infra`). It runs PostgreSQL (`pgvector`, host port `5434`), Redis, the backend on `:8081` (built from `infra/docker/backend.Dockerfile` on a Java 25 JRE, running as a non-root user; profiles `prod,gpt`, where the `prod` group also activates `bedrock` but `gpt` loads last, so OpenAI is used), Prometheus (`:9090`) and Grafana (`:3001`, with the Prometheus data source and a JVM dashboard provisioned automatically). Copy `infra/.example` to `infra/.env` and fill in `POSTGRES_DB`, `POSTGRES_USER` and `POSTGRES_PASSWORD`, plus `JWT_SECRET` and `OPENAI_API_KEY`. Leave `REDIS_HOST` empty to use the local Redis container, or set the `REDIS_*` values to use a hosted Redis such as Upstash. The Postgres data volume is declared `external`, so create it once first:

```powershell
cd infra
docker volume create docmind-backend_vtpgdata
docker compose up -d --build
```

Stop the stack from the same folder with `docker compose stop` (keeps containers) or `docker compose down` (removes containers; data volumes are kept).