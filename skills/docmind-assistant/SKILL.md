---
name: docmind-assistant
description: Connect to a DocMind backend via Remote MCP (/mcp) or A2A (/.well-known/agent.json and /api/v1/a2a/tasks) to list documents, run semantic search, ask grounded questions with citations, and compact conversations.
---

# DocMind Assistant Skill

Use this skill when an agent needs to interact with a running **DocMind** knowledge base (`dev` OpenAI or `prod` AWS Bedrock) over **MCP** or **A2A**.

## Authentication

All protected endpoints (`/mcp`, `/api/v1/a2a/tasks`, `/api/v1/chat/**`) require a valid DocMind JWT Bearer token:

```http
Authorization: Bearer <DOCMIND_JWT_TOKEN>
```

Obtain a token via `POST /api/v1/auth/login` with your DocMind credentials. Do **not** hardcode tokens or secrets in skill files or prompts.

## Option A: Remote MCP Server (`/mcp`)

DocMind exposes a Spring AI WebMVC Streamable HTTP MCP endpoint at:

- **Endpoint:** `<DOCMIND_BASE_URL>/mcp`
- **Transport:** `streamable-http`

### Available MCP Tools (Allowlist-Protected)

1. `list_documents` — Lists documents owned by the authenticated user (`id`, `filename`, `status`, `totalChunks`).
2. `search_documents` — Semantic chunk search (`query`, optional `documentId`, optional `topK`).
3. `ask_docmind` — Grounded RAG Q&A (`question`, optional `conversationId`, optional `documentId`) returning answer + citations.
4. `compact_conversation` — Summarizes older messages while keeping the latest 10 messages intact (`conversationId`).

## Option B: Agent-to-Agent (A2A) Protocol

1. **Discover capabilities (public):**
   ```http
   GET <DOCMIND_BASE_URL>/.well-known/agent.json
   ```
2. **Execute an A2A task (authenticated):**
   ```http
   POST <DOCMIND_BASE_URL>/api/v1/a2a/tasks
   Authorization: Bearer <DOCMIND_JWT_TOKEN>
   Content-Type: application/json

   {
     "taskId": "optional-client-task-id",
     "skill": "document-qa",
     "message": "Summarize the key risks in the annual report.",
     "conversationId": "optional-conversation-id",
     "documentId": "optional-document-uuid"
   }
   ```

Supported `skill` values:
- `document-qa` — Grounded RAG answer with source citations and conversation context preservation.
- `semantic-search` — Vector similarity search over user-owned chunks.
- `conversation-compact` — Compacts older conversation turns into a persisted summary.

## Guardrails & Safety

- Prompt-injection and instruction-override inputs are rejected (`400 Bad Request`).
- Sensitive PII and API keys are redacted on input and output.
- Document-scoped queries with no relevant retrieved chunks return a grounded refusal without calling the LLM.
- MCP tool calls are enforced against `app.mcp.allowed-tools`.
